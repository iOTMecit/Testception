#!/usr/bin/env python3
"""Extract the *planned* STEP logs from an existing generated Selenium test file.
These are NOT assertions that Selenium successfully executed those operations.
"""
from pathlib import Path
import re, argparse

p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--source',type=Path,required=True)
p.add_argument('--output',type=Path,required=True)
args=p.parse_args()
s=args.source.read_text(encoding='utf-8')
lines=['Retroboard generated Selenium test action checklist',
       'WARNING: these are PLANNED actions. Check the visible-run pass-logs/modern-raw.log for STEP_SKIPPED.',
       'WARNING: each method may have extra unlogged setup actions, including driver.get and prelude input/Enter.','']
for method in ('test000','test004'):
    match=re.search(r'public void '+method+r'\(\) throws Exception \{(.*?)(?=\n\s*\}\n\s*@Test|\n\s*\}\n\s*\})',s,re.S)
    if not match:
        raise SystemExit(f'Cannot find {method} in {args.source}')
    body=match.group(1)
    acts=re.findall(r'System\.out\.println\("STEP: ([^"\\]*)"\)',body)
    lines.extend((f'=== {method} ===',f'{len(acts)} logged planned steps; starts with driver.get(APP_URL) and possibly an extra login prelude.'))
    step_matches = list(re.finditer(r'System\.out\.println\(\"STEP: ([^\"\\]*)\"\)', body))
    for i, sm in enumerate(step_matches, 1):
        action_log = sm.group(1)
        bits = action_log.split(' | ')
        action = bits[0] if bits else ''
        label = bits[1] if len(bits) > 1 else ''
        end_of_try = body.find('} catch', sm.end())
        step_code = body[sm.end():end_of_try if end_of_try >= 0 else sm.end()+1000]
        input_match = re.search(r'safeType\(\"[^\"]+\",\s*\"([^\"]*)\"\)',step_code)
        select_match = re.search(r'safeSelect\(\"[^\"]+\",\s*\"([^\"]*)\"\)',step_code)
        nav_match = re.search(r'driver\.get\(\"([^\"]+)\"\)',step_code)
        info = f'{action} {label}'.strip()
        if input_match:
            info += f' → value={input_match.group(1)!r}'
        if select_match:
            info += f' → option={select_match.group(1)!r}'
        if nav_match:
            info += f' → URL={nav_match.group(1)}'
        if 'sendKeys(Keys.ENTER)' in step_code:
            info += ' + ENTER'
        lines.append(f'{i:02d}. {info}')
    lines.append('')
args.output.parent.mkdir(parents=True,exist_ok=True)
args.output.write_text('\n'.join(lines)+'\n',encoding='utf-8')
print('Wrote:',args.output)
