package tests;

import java.util.List;

import coverage.CodeCoverage;
import io.webfolder.cdp.session.Session;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.ui.Select;
import utils.BasePageObject;
import utils.DriverProvider;
import utils.Properties;
import utils.SessionProvider;

public class GeneratedTestSuiteFiredCoverage {

	private static WebDriver driver;
	private static Session session;
	private static CodeCoverage codeCoverage;
	private static BasePageObject basePageObject;


	private void highlight(WebElement element) {
		try {
			((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
				"arguments[0].scrollIntoView({block: 'center', inline: 'center'});" +
				"arguments[0].style.border='4px solid red';" +
				"arguments[0].style.backgroundColor='yellow';",
				element
			);
			Thread.sleep(700);
		} catch (Exception e) {}
	}

	private boolean isVisibleAndEnabled(WebElement element) {
		try {
			return element != null && element.isDisplayed() && element.isEnabled();
		} catch (Exception e) {
			return false;
		}
	}

	private String norm(String value) {
		if (value == null) return "";
		return value.trim().toLowerCase();
	}

	private void clickElementHard(WebElement element) throws Exception {
		highlight(element);

		try {
			element.click();
		} catch (Exception e1) {
			try {
				((org.openqa.selenium.JavascriptExecutor) driver)
					.executeScript("arguments[0].click();", element);
			} catch (Exception e2) {
				((org.openqa.selenium.JavascriptExecutor) driver)
					.executeScript(
						"var ev = new MouseEvent('click', {bubbles:true, cancelable:true, view:window}); arguments[0].dispatchEvent(ev);",
						element
					);
			}
		}

		Thread.sleep(1500);
	}
	private WebElement findVisibleElement(String xpath) throws Exception {
		if (xpath == null || xpath.trim().isEmpty()) {
			throw new RuntimeException("Empty xpath");
		}
		List<WebElement> elements = driver.findElements(By.xpath(xpath));
		if (elements == null || elements.isEmpty()) {
			throw new RuntimeException("Element not found: " + xpath);
		}
		// Modal/pop-up durumlarında genellikle son görünen element aktif olur.
		for (int i = elements.size() - 1; i >= 0; i--) {
			WebElement element = elements.get(i);
			if (isVisibleAndEnabled(element)) {
				return element;
			}
		}

		// Hiç visible yoksa Selenium'un hata vermesi yerine son elementi döndürüp
		// JS click/scroll fallback'e şans verelim.
		return elements.get(elements.size() - 1);
	}
	private void safeClick(String xpath) throws Exception {
	if (xpath == null || xpath.trim().isEmpty()) return;
		WebElement element = findVisibleElement(xpath);
		clickElementHard(element);
	}
	private void safeSaveButtonClick(String xpath) throws Exception {
		System.out.println("SAVE_HELPER_START: " + xpath);

		String[] directXpaths = new String[] {
			xpath,

			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'save')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'create')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'submit')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'done')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'register')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'sign up')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'sign in')]",
			"//*[self::button or self::a or self::input][contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'login')]",
			"//button[@type='submit']",
			"//input[@type='submit']",
			"(//form//button)[last()]",
		};

		Exception last = null;

		for (String candidate : directXpaths) {
			if (candidate == null || candidate.trim().isEmpty()) continue;

			try {
				List<WebElement> found = driver.findElements(By.xpath(candidate));
				System.out.println("SAVE_HELPER_XPATH: " + candidate + " count=" + found.size());

				for (WebElement element : found) {
					if (!isVisibleAndEnabled(element)) continue;

					String txt = norm(element.getText());
					String val = norm(element.getAttribute("value"));
					String aria = norm(element.getAttribute("aria-label"));
					String type = norm(element.getAttribute("type"));
					String cls = norm(element.getAttribute("class"));

					String combined = txt + " " + val + " " + aria + " " + type + " " + cls;
					System.out.println("SAVE_HELPER_CANDIDATE: " + combined);

					if (
						combined.contains("save") ||
						combined.contains("create") ||
						combined.contains("submit") ||
						combined.contains("done") ||
						combined.contains("register") ||
						combined.contains("sign up") ||
						combined.contains("sign in") ||
						combined.contains("login") ||
						"submit".equals(type)
					) {
						clickElementHard(element);
						System.out.println("SAVE_HELPER_CLICK_DONE");
						return;
					}
				}
			} catch (Exception e) {
				last = e;
			}
		}

		try {
			List<WebElement> all = driver.findElements(By.xpath("//button | //a | //input[@type='submit'] | //input[@type='button']"));
			System.out.println("SAVE_HELPER_SCAN_COUNT=" + all.size());

			for (WebElement element : all) {
				if (!isVisibleAndEnabled(element)) continue;

				String txt = norm(element.getText());
				String val = norm(element.getAttribute("value"));
				String aria = norm(element.getAttribute("aria-label"));
				String cls = norm(element.getAttribute("class"));
				String type = norm(element.getAttribute("type"));

				String combined = txt + " " + val + " " + aria + " " + cls + " " + type;
				System.out.println("SAVE_HELPER_SCAN_ELEMENT: " + combined);

				if (
					combined.contains("save") ||
					combined.contains("create") ||
					combined.contains("submit") ||
					combined.contains("done") ||
					combined.contains("register") ||
					combined.contains("sign up") ||
					combined.contains("sign in") ||
					combined.contains("login") ||
					"submit".equals(type)
				) {
					clickElementHard(element);
					System.out.println("SAVE_HELPER_CLICK_DONE_BY_SCAN");
					return;
				}
			}
		} catch (Exception e) {
			last = e;
		}

		try {
			WebElement active = driver.switchTo().activeElement();
			active.sendKeys(Keys.ENTER);
			Thread.sleep(1500);
			System.out.println("SAVE_HELPER_DONE_BY_ENTER");
			return;
		} catch (Exception e) {
			last = e;
		}

		try {
			WebElement form = driver.findElement(By.xpath("//form"));
			highlight(form);
			form.submit();
			Thread.sleep(1500);
			System.out.println("SAVE_HELPER_DONE_BY_FORM_SUBMIT");
			return;
		} catch (Exception e) {
			last = e;
		}

		System.out.println("SAVE_HELPER_FAILED: " + xpath);
		if (last != null) throw last;
	}

	private void safeType(String xpath, String value) throws Exception {
		if (xpath == null || xpath.trim().isEmpty()) return;

		WebElement element = findVisibleElement(xpath);
		String readOnly = element.getAttribute("readonly");
		String disabled = element.getAttribute("disabled");
		String ariaReadOnly = element.getAttribute("aria-readonly");

		if (
			!element.isDisplayed()
			|| !element.isEnabled()
			|| readOnly != null
			|| disabled != null
			|| "true".equalsIgnoreCase(ariaReadOnly)
		) {
			throw new org.openqa.selenium.InvalidElementStateException(
				"Element is not editable: " + xpath
			);
		}
		highlight(element);

		try {
			element.clear();
			element.sendKeys(value);
		} catch (Exception e) {
			Thread.sleep(500);
			element.clear();
			element.sendKeys(value);
		}

		Thread.sleep(800);
	}

	private void safeSelect(String xpath, String value) throws Exception {
		if (xpath == null || xpath.trim().isEmpty()) return;

		WebElement element = findVisibleElement(xpath);
		highlight(element);

		Select select = new Select(element);

		try {
			select.selectByVisibleText(value);
		} catch (Exception e) {
			boolean selected = false;

			for (WebElement option : select.getOptions()) {
				String txt = option.getText().trim().toLowerCase();

				if (txt.contains(value.trim().toLowerCase())) {
					option.click();
					selected = true;
					break;
				}
			}

			if (!selected && select.getOptions().size() > 1) {
				select.getOptions().get(1).click();
			}
		}

		Thread.sleep(800);
	}


	@BeforeClass
	public static void oneTimeSetUp() throws Exception {
		driver = DriverProvider.getInstance().getDriver();
		driver.manage().window().maximize();
		session = SessionProvider.getInstance().createSession(driver);
		codeCoverage = new CodeCoverage(session);
		driver.get(Properties.app_url);
		basePageObject = new BasePageObject(driver);
	}

	@Before
	public void setUp() throws Exception {
		Thread.sleep(250);
	}

	@Test()
	public void test000() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test000");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')]"); }
	}

	@Test()
	public void test001() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test001");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
	}

	@Test()
	public void test002() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test002");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')]"); }
	}

	@Test()
	public void test003() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test003");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:savings goal");
			safeType("//INPUT[@id = 'input_name']", "Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:1000");
			safeSelect("//SELECT[@id = 'input_start_currency']", "1000");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:1000");
			safeType("//INPUT[@id = 'input_goal_balance']", "1000");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: CLICK | Confirm and save | commit:confirm and save");
			safeClick("//BUTTON[@id = 'button_step2_save']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@id = 'button_step2_save']"); }
	}

	@Test()
	public void test004() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test004");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:savings goal");
			safeType("//INPUT[@id = 'input_name']", "Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:1000");
			safeType("//INPUT[@id = 'input_goal_balance']", "1000");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
	}

	@Test()
	public void test005() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test005");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $440. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$440. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$440. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$440. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | input:describe expense and press enter to add:grocery shopping");
			safeType("//INPUT[@id = 'add_transaction_text']", "Grocery Shopping");
			findVisibleElement("//INPUT[@id = 'add_transaction_text']").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_text']"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | input:transaction amount:50");
			safeType("//INPUT[@id = 'add_transaction_amount']", "50");
			findVisibleElement("//INPUT[@id = 'add_transaction_amount']").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_amount']"); }
		try {
			System.out.println("STEP: CLICK |  | click:button:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/button[1]");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/BUTTON[1]"); }
	}

	@Test()
	public void test006() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test006");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//DIV[contains(normalize-space(.), 'Add')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Add')]"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:new savings wallet");
			safeType("//INPUT[@id = 'input_name']", "New Savings Wallet");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
	}

	@Test()
	public void test007() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test007");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//DIV[contains(normalize-space(.), 'Add')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Add')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state65.html -> state69.html | graph_gap_resume:state65.html->state69.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $410. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$410. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$410. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$410. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | input:describe expense and press enter to add:grocery shopping");
			safeType("//INPUT[@id = 'add_transaction_text']", "Grocery Shopping");
			findVisibleElement("//INPUT[@id = 'add_transaction_text']").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_text']"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | input:transaction amount:50");
			safeType("//INPUT[@id = 'add_transaction_amount']", "50");
			findVisibleElement("//INPUT[@id = 'add_transaction_amount']").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_amount']"); }
	}

	@Test()
	public void test008() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test008");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//DIV[contains(normalize-space(.), 'Add')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Add')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state65.html -> state69.html | graph_gap_resume:state65.html->state69.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')]"); }
	}

	@Test()
	public void test009() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test009");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')]"); }
	}

	@Test()
	public void test010() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test010");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button']"); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency']"); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit']"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets"); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | set total to | click:a:set total to");
			safeClick("//A[@id = 'set_total_to_button']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'set_total_to_button']"); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Total | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:500");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "500");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Set | commit:set");
			safeClick("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
	}

	@Test()
	public void test011() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test011");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency']"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance']"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency']"); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]"); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')]"); }
	}

	@Test()
	public void test012() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test012");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
	}

	@Test()
	public void test013() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test013");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit']"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')]"); }
	}

	@Test()
	public void test014() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test014");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | × | click:button:×");
			safeClick("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
	}

	@Test()
	public void test015() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test015");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]"); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')]"); }
	}

	@Test()
	public void test016() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test016");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Restore your password | click:a:restore your password");
			safeClick("//A[contains(normalize-space(.), 'Restore your password')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Restore your password')]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:foo@bar.com");
			safeType("//INPUT[@id = 'input_email']", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:foobar123");
			safeType("//INPUT[@id = 'input_password']", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:foo@bar.com");
			safeType("//INPUT[@id = 'input_login']", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:foobar123");
			safeType("//INPUT[@id = 'input_email']", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
	}

	@Test()
	public void test017() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test017");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Restore your password | click:a:restore your password");
			safeClick("//A[contains(normalize-space(.), 'Restore your password')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Restore your password')]"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:foo@bar.com");
			safeType("//INPUT[@id = 'input_email']", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: CLICK | Restore | commit:restore");
			safeClick("//INPUT[@id = 'restore_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'restore_modal_form_submit']"); }
	}

	@Test()
	public void test018() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test018");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]"); }
		try {
			System.out.println("STEP: INPUT | Username or Email | input:username or email:foo@bar.com");
			safeType("//INPUT[@id = 'input_username']", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_username']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
		try {
			System.out.println("STEP: CLICK | Sign In | commit:sign in");
			safeClick("//INPUT[@id = 'signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'signin_modal_form_submit']"); }
	}

	@Test()
	public void test019() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test019");
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')]"); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:foo@bar.com");
			safeType("//INPUT[@id = 'input_login']", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login']"); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:qa test value");
			safeType("//INPUT[@id = 'input_email']", "QA Test Value");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
	}

	@Test()
	public void test020() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test020");
		System.out.println("SCENARIO_REASON: Navigating to the Sign In page from the home page.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("//A[contains(normalize-space(.), 'Sign In')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Sign In')]"); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("//A[contains(normalize-space(.), 'Sign In')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Sign In')]"); }
	}

	@Test()
	public void test021() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test021");
		System.out.println("SCENARIO_REASON: Navigating to the Sign In page from the home page.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("//A[contains(normalize-space(.), 'Sign In')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Sign In')]"); }
		try {
			System.out.println("STEP: INPUT | Username or Email | input:username or email:foo@bar.com");
			safeType("//INPUT[@id = 'input_username']", "foo@bar.com");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_username']"); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password']"); }
	}

	@After
	public void saveIntermediateReport() throws Exception {
		try {
			if (codeCoverage != null) {
				codeCoverage.saveCoverage(true);
				codeCoverage.resetCoveragePerTest();
			}
		} catch (Exception e) {
			System.out.println("COVERAGE_SAVE_SKIPPED");
		}
	}

	@AfterClass
	public static void tearDown() throws Exception {
		try {
			if (codeCoverage != null) {
				codeCoverage.saveCoverage(false);
			}
		} catch (Exception e) {
			System.out.println("FINAL_COVERAGE_SAVE_SKIPPED");
		}

		try {
			if (session != null) session.close();
		} catch (Exception e) {}

		try {
			if (driver != null) driver.quit();
		} catch (Exception e) {}
	}
}
