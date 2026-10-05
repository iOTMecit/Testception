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

public class GeneratedTestSuiteCheckedCoverage {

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
		System.out.println("SCENARIO_REASON: Testing the public Create new account / Sign up flow by clicking the 'Let's start' button after filling the required input field.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:zmvvttkg");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "ZMVVTtkg");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: CLICK | Create a new session | add_or_open:create a new session");
			safeClick("//BUTTON[contains(normalize-space(.), 'Create a new session')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Create a new session')]"); }
	}

	@Test()
	public void test001() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test001");
		System.out.println("SCENARIO_REASON: Testing the public Create new account / Sign up flow by clicking the 'Let's start' button after filling the required input field.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:zmvvttkg");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "ZMVVTtkg");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: CLICK | Retrospected A good way of ranting in an Agile way | crud_or_detail:retrospected a good way of ranting in an agile way");
			safeClick("//A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]"); }
	}

	@Test()
	public void test002() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test002");
		System.out.println("SCENARIO_REASON: Testing the public Create new account / Sign up flow by clicking the 'Let's start' button after filling the required input field.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:zmvvttkg");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "ZMVVTtkg");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state12.html -> state13.html | graph_gap_resume:state12.html->state13.html");
			driver.get("http://localhost:4000/");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4000/"); }
		try {
			System.out.println("STEP: CLICK | Create Advanced Welcome to Retrospected Click below and start retrospecting: Create a new session | add_or_open:create advanced welcome to retrospected click below and start retrospecting: create a new session");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]"); }
	}

	@Test()
	public void test003() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test003");
		System.out.println("SCENARIO_REASON: Testing the public Create new account / Sign up flow by clicking the 'Let's start' button after filling the required input field.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:zmvvttkg");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "ZMVVTtkg");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state12.html -> state13.html | graph_gap_resume:state12.html->state13.html");
			driver.get("http://localhost:4000/");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4000/"); }
		try {
			System.out.println("STEP: CLICK | Create a new session | add_or_open:create a new session");
			safeClick("//BUTTON[contains(normalize-space(.), 'Create a new session')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Create a new session')]"); }
	}

	@Test()
	public void test004() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test004");
		System.out.println("SCENARIO_REASON: Testing the public Create new account / Sign up flow by clicking the 'Let's start' button after filling the required input field.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:zmvvttkg");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "ZMVVTtkg");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state12.html -> state13.html | graph_gap_resume:state12.html->state13.html");
			driver.get("http://localhost:4000/");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4000/"); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state13.html -> state14.html | graph_gap_resume:state13.html->state14.html");
			driver.get("http://localhost:4000/");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4000/"); }
		try {
			System.out.println("STEP: CLICK | Retrospected A good way of ranting in an Agile way | crud_or_detail:retrospected a good way of ranting in an agile way");
			safeClick("//A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]"); }
	}

	@Test()
	public void test005() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test005");
		System.out.println("SCENARIO_REASON: Testing the transition to the next state by clicking on the 'Retrospected A good way of ranting in an Agile way' link.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:twvbtzcv");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "TwVBtZCv");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Retrospected A good way of ranting in an Agile way | crud_or_detail:retrospected a good way of ranting in an agile way");
			safeClick("//A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]"); }
		try {
			System.out.println("STEP: INPUT | TwVBtZCv | input:twvbtzcv:ujgnxpdb");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "uJgnXPDB");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: CLICK | Create a new session | add_or_open:create a new session");
			safeClick("//BUTTON[contains(normalize-space(.), 'Create a new session')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Create a new session')]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:tecuaypa");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "TEcUAyPA");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:ptmlcjbo");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "ptMlCjbO");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:undbiold");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "undbiOlD");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  | click:button:");
			safeClick("//BUTTON[@title = 'Invite']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@title = 'Invite']"); }
		try {
			System.out.println("STEP: INPUT | TEcUAyPA | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:autcqgjy");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "aUtCQGJy");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | ptMlCjbO | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:rzgwgmhp");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "RZgwGMhP");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | undbiOlD | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:vhehpytf");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "vheHPyTf");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  Copy URL to Clipboard | crud_or_detail: copy url to clipboard");
			safeClick("//BUTTON[contains(normalize-space(.), ' Copy URL to Clipboard')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), ' Copy URL to Clipboard')]"); }
		try {
			System.out.println("STEP: INPUT | aUtCQGJy | input:autcqgjy:dlzedsiq");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "dLzEDsIQ");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | RZgwGMhP | input:rzgwgmhp:szuwksca");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "szUWkSCA");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | vheHPyTf | input:vhehpytf:dfwmmjve");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "DfwMMJvE");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Ok | click:button:ok");
			safeClick("//BUTTON[contains(normalize-space(.), 'Ok')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Ok')]"); }
		try {
			System.out.println("STEP: INPUT | dLzEDsIQ | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:thjctcku");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "THJcTcku");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | szUWkSCA | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:egapzsur");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "EGaPZsUR");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | DfwMMJvE | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:oblomtou");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "oblomtou");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | menu | click:button:menu");
			safeClick("//BUTTON[@id = 'crawljax-menu']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@id = 'crawljax-menu']"); }
		try {
			System.out.println("STEP: INPUT | THJcTcku | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:cocqgtff");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "CocqgtFf");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | EGaPZsUR | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:ihsyqbes");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "IHSyqBes");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | oblomtou | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:gkyouoxk");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "gKYOuoXk");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  Leave | click:button: leave");
			safeClick("//BUTTON[contains(normalize-space(.), ' Leave')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), ' Leave')]"); }
		try {
			System.out.println("STEP: CLICK |  Logout | click:button: logout");
			safeClick("//BUTTON[@id = 'crawljax-logout']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@id = 'crawljax-logout']"); }
	}

	@Test()
	public void test006() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test006");
		System.out.println("SCENARIO_REASON: Testing the transition to the next state by clicking on the 'Retrospected A good way of ranting in an Agile way' link.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:twvbtzcv");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "TwVBtZCv");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Retrospected A good way of ranting in an Agile way | crud_or_detail:retrospected a good way of ranting in an agile way");
			safeClick("//A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]"); }
		try {
			System.out.println("STEP: INPUT | TwVBtZCv | input:twvbtzcv:ujgnxpdb");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "uJgnXPDB");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: CLICK | Create a new session | add_or_open:create a new session");
			safeClick("//BUTTON[contains(normalize-space(.), 'Create a new session')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Create a new session')]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:tecuaypa");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "TEcUAyPA");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:ptmlcjbo");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "ptMlCjbO");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:undbiold");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "undbiOlD");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  | click:button:");
			safeClick("//BUTTON[@title = 'Invite']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@title = 'Invite']"); }
		try {
			System.out.println("STEP: INPUT | TEcUAyPA | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:autcqgjy");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "aUtCQGJy");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | ptMlCjbO | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:rzgwgmhp");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "RZgwGMhP");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | undbiOlD | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:vhehpytf");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "vheHPyTf");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  Copy URL to Clipboard | crud_or_detail: copy url to clipboard");
			safeClick("//BUTTON[contains(normalize-space(.), ' Copy URL to Clipboard')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), ' Copy URL to Clipboard')]"); }
		try {
			System.out.println("STEP: INPUT | aUtCQGJy | input:autcqgjy:dlzedsiq");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "dLzEDsIQ");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | RZgwGMhP | input:rzgwgmhp:szuwksca");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "szUWkSCA");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | vheHPyTf | input:vhehpytf:dfwmmjve");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "DfwMMJvE");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Ok | click:button:ok");
			safeClick("//BUTTON[contains(normalize-space(.), 'Ok')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Ok')]"); }
		try {
			System.out.println("STEP: INPUT | dLzEDsIQ | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:thjctcku");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "THJcTcku");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | szUWkSCA | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:egapzsur");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "EGaPZsUR");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | DfwMMJvE | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:oblomtou");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "oblomtou");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | menu | click:button:menu");
			safeClick("//BUTTON[@id = 'crawljax-menu']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@id = 'crawljax-menu']"); }
		try {
			System.out.println("STEP: INPUT | THJcTcku | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:cocqgtff");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "CocqgtFf");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | EGaPZsUR | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:ihsyqbes");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "IHSyqBes");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | oblomtou | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:gkyouoxk");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "gKYOuoXk");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  Leave | click:button: leave");
			safeClick("//BUTTON[contains(normalize-space(.), ' Leave')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), ' Leave')]"); }
		try {
			System.out.println("STEP: CLICK | Fork me on | click:a:fork me on");
			safeClick("//A[contains(normalize-space(.), 'Fork me on')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Fork me on')]"); }
	}

	@Test()
	public void test007() throws Exception {
		codeCoverage.setTestCaseNameBeingExecuted("test007");
		System.out.println("SCENARIO_REASON: Testing the transition to the next state by clicking on the 'Retrospected A good way of ranting in an Agile way' link.");
		driver.get(Properties.app_url);
		Thread.sleep(250);
		try {
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[1]/INPUT[1]")).sendKeys("john@phoenix-trello.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/DIV[2]/INPUT[1]")).sendKeys("12345678");
			safeClick("/HTML[1]/BODY[1]/MAIN[1]/DIV[1]/DIV[1]/MAIN[1]/FORM[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/input[1]:twvbtzcv");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "TwVBtZCv");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Retrospected A good way of ranting in an Agile way | crud_or_detail:retrospected a good way of ranting in an agile way");
			safeClick("//A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Retrospected A good way of ranting in an Agile way')]"); }
		try {
			System.out.println("STEP: INPUT | TwVBtZCv | input:twvbtzcv:ujgnxpdb");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]", "uJgnXPDB");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK | Let's start | click:button:let's start");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/BUTTON[1]"); }
		try {
			System.out.println("STEP: CLICK | Create a new session | add_or_open:create a new session");
			safeClick("//BUTTON[contains(normalize-space(.), 'Create a new session')]");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Create a new session')]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[1]/div[1]/div[1]/div[1]/input[1]:tecuaypa");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "TEcUAyPA");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[2]/div[1]/div[1]/div[1]/input[1]:ptmlcjbo");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "ptMlCjbO");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT |  | edge_replay:input:/html[1]/body[1]/div[1]/div[1]/div[1]/div[1]/div[2]/div[1]/div[2]/div[3]/div[1]/div[1]/div[1]/input[1]:undbiold");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "undbiOlD");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: CLICK |  | click:button:");
			safeClick("//BUTTON[@title = 'Invite']");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@title = 'Invite']"); }
		try {
			System.out.println("STEP: INPUT | TEcUAyPA | input:tecuaypa:autcqgjy");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "aUtCQGJy");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | ptMlCjbO | input:ptmlcjbo:rzgwgmhp");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "RZgwGMhP");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
		try {
			System.out.println("STEP: INPUT | undbiOlD | input:undbiold:vhehpytf");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "vheHPyTf");
			Thread.sleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]"); }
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
