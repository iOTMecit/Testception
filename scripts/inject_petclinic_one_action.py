#!/usr/bin/env python3
"""Temporarily inject a minimal JUnit test method into an existing coverage-enabled test class."""
import argparse
from pathlib import Path

METHOD = 'test998'
MARKER = 'TESTCEPTION_PETCLINIC_ONE_ACTION_V1'
ADDITION = f'''
    // {MARKER}
    @org.junit.Test
    public void {METHOD}() throws Exception {{
        // Initial navigation is SETUP, not a user interaction.
        driver.get(APP_URL);
        System.out.println("PETCLINIC_PILOT_READY: " + driver.getCurrentUrl());
        org.openqa.selenium.WebElement owners =
            new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(30))
            .until(org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(
                org.openqa.selenium.By.xpath(
                    "//a[contains(normalize-space(.), 'Owners')]")));
        System.out.println("STEP: CLICK | Owners | petclinic_single_action");
        owners.click(); // EXACTLY ONE business interaction.
        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(15))
            .until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(
                org.openqa.selenium.By.xpath(
                    "//a[normalize-space(.)='All']")));
        System.out.println("PETCLINIC_ONE_ACTION_POSTCONDITION: PASS | All visible");
        Thread.sleep(1100L);
    }}

'''


def inject(source: Path):
    with source.open('r', encoding='utf-8', newline='') as fh:
        old = fh.read()
    if MARKER in old:
        raise SystemExit('ERROR: Pilot method already injected; restore backup before retrying.')
    if f'void {METHOD}(' in old:
        raise SystemExit(f'ERROR: {METHOD} already exists. Cannot overwrite generated test.')
    for requirement in ['class GeneratedTestSuiteFiredTest', 'WebDriver driver', 'APP_URL', 'coverageWatcher']:
        if requirement not in old:
            raise SystemExit(f'ERROR: Cannot verify expected existing test infrastructure ({requirement}).')
    pos = old.rfind('}')
    if pos <= 0:
        raise SystemExit('ERROR: Last closing brace not found.')
    if old[pos+1:].strip():
        raise SystemExit('ERROR: Unexpected content following class closing brace.')
    new = old[:pos] + ADDITION + old[pos:]
    with source.open('w', encoding='utf-8', newline='') as fh:
        fh.write(new)
    print(f'Injected {METHOD}: one Owners click + visible All postcondition. Original is backed up by runner.')


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--source', required=True, type=Path)
    args = p.parse_args()
    inject(args.source)

if __name__ == '__main__':
    main()
