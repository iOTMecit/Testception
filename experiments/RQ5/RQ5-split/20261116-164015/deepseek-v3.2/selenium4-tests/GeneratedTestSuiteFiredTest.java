package tests;

import java.util.List;

import org.junit.BeforeClass;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.HasCdp;
import org.junit.Rule;
import org.junit.AssumptionViolatedException;
import org.junit.rules.TestWatcher;
import org.junit.runner.Description;
import coverage.Selenium4JsCoverage;

public class GeneratedTestSuiteFiredTest {

	
	// TESTCEPTION_ADAPTIVE_SLEEP_V1
	private static final double TESTCEPTION_WAIT_SCALE =
		resolveTestceptionWaitScale();

	private static final boolean TESTCEPTION_VISUAL_HIGHLIGHT =
		Boolean.parseBoolean(
			System.getenv().getOrDefault(
				"TESTCEPTION_VISUAL_HIGHLIGHT",
				"true"
			)
		);

	private static double resolveTestceptionWaitScale() {
		String raw = System.getenv().getOrDefault(
			"TESTCEPTION_WAIT_SCALE",
			"1.0"
		);

		try {
			double value = Double.parseDouble(raw.trim());
			if (value < 0.0) return 0.0;
			if (value > 10.0) return 10.0;
			return value;
		} catch (Exception ignored) {
			return 1.0;
		}
	}

	private static void adaptiveSleep(long baseMilliseconds)
			throws InterruptedException {
		long scaled = Math.round(
			baseMilliseconds * TESTCEPTION_WAIT_SCALE
		);

		if (scaled > 0L) {
			Thread.sleep(scaled);
		}
	}

private static WebDriver driver;
	private static final String APP_URL =
		System.getenv().getOrDefault(
			"TESTCEPTION_APP_URL",
			System.getenv().getOrDefault(
				"TESTCEPTION_WAIT_URL",
				"http://localhost:3000/"
			)
		);
	private static Selenium4JsCoverage jsCoverage;
	private static boolean driverBroken = false;
	private static int testsStarted = 0;
	private static final int BROWSER_RECYCLE_EVERY = browserRecycleEvery();

	private static int browserRecycleEvery() {
		String raw = System.getenv().getOrDefault(
			"TESTCEPTION_BROWSER_RECYCLE_EVERY",
			"1"
		);
		try {
			int value = Integer.parseInt(raw.trim());
			return Math.max(0, value);
		} catch (Exception e) {
			return 1;
		}
	}

	private static WebDriver createChromeDriver() {
		ChromeOptions options = new ChromeOptions();
		boolean headless = Boolean.parseBoolean(
			System.getenv().getOrDefault(
				"TESTCEPTION_HEADLESS",
				"false")
		);

		if (headless) {
			options.addArguments("--headless=new");
		}

		options.addArguments("--remote-allow-origins=*");

		/*
		 * Do not call manage().window().maximize() after Chrome startup.
		 * Chrome 114 occasionally loses the initial window before that
		 * command is processed and returns "no such window".
		 */
		options.addArguments("--window-size=1920,1080");

		RuntimeException lastError = null;

		for (int attempt = 1; attempt <= 3; attempt++) {
			try {
				return new ChromeDriver(options);
			} catch (RuntimeException e) {
				lastError = e;

				System.out.println(
					"SELENIUM4_BROWSER_CREATE_RETRY | attempt="
					+ attempt
					+ "/3 | "
					+ e.getClass().getSimpleName()
					+ " | "
					+ String.valueOf(e.getMessage())
				);

				if (attempt < 3) {
					try {
						Thread.sleep(750L);
					} catch (InterruptedException interrupted) {
						Thread.currentThread().interrupt();
						throw new RuntimeException(
							"Interrupted while retrying ChromeDriver creation",
							interrupted
						);
					}
				}
			}
		}

		throw lastError != null
			? lastError
			: new IllegalStateException(
				"ChromeDriver creation failed"
			);
	}
	private static boolean isFatalDriverError(Throwable error) {
		Throwable current = error;
		while (current != null) {
			if (current instanceof org.openqa.selenium.TimeoutException
					|| current instanceof org.openqa.selenium.NoSuchSessionException) {
				return true;
			}

			String className = current.getClass().getName();
			String message = String.valueOf(current.getMessage()).toLowerCase();
			if (className.contains("UnreachableBrowserException")
					|| message.contains("java.util.concurrent.timeoutexception")
					|| message.contains("chrome not reachable")
					|| message.contains("disconnected")
					|| message.contains("invalid session id")) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}

	private static void markDriverBroken(Throwable error) {
		if (!isFatalDriverError(error)) return;
		driverBroken = true;
		System.out.println(
			"SELENIUM4_DRIVER_MARKED_BROKEN | "
			+ error.getClass().getSimpleName()
			+ " | "
			+ String.valueOf(error.getMessage())
		);
	}

	private static void recycleBrowser(String reason) {
		System.out.println(
			"SELENIUM4_BROWSER_RECYCLE_START | reason=" + reason
			+ " | testsStarted=" + testsStarted
		);

		boolean oldDriverBroken = driverBroken;
		WebDriver oldDriver = driver;

		if (!oldDriverBroken && jsCoverage != null) {
			try {
				jsCoverage.prepareForBrowserRecycle();
			} catch (RuntimeException prepareError) {
				oldDriverBroken = true;
				driverBroken = true;
				System.out.println(
					"SELENIUM4_OLD_COVERAGE_PREPARE_WARNING | "
					+ prepareError.getClass().getSimpleName()
					+ " | "
					+ String.valueOf(prepareError.getMessage())
				);
			}
		}

		/*
		 * TESTCEPTION_BROWSER_REBIND_RETRY_V1
		 * Treat Chrome creation + HasCdp validation + coverage rebind
		 * as one atomic replacement transaction.
		 */
		WebDriver replacementDriver = null;
		RuntimeException lastReplacementError = null;

		for (int attempt = 1; attempt <= 3; attempt++) {
			WebDriver candidate = null;
			try {
				candidate = createChromeDriver();

				if (!(candidate instanceof HasCdp)) {
					throw new IllegalStateException(
						"Fresh Chrome driver does not implement HasCdp"
					);
				}

				jsCoverage.rebindToNewDriver((HasCdp) candidate);
				replacementDriver = candidate;
				lastReplacementError = null;
				break;
			} catch (RuntimeException replacementError) {
				lastReplacementError = replacementError;

				System.out.println(
					"SELENIUM4_BROWSER_REBIND_RETRY | attempt="
					+ attempt
					+ " | "
					+ replacementError.getClass().getSimpleName()
					+ " | "
					+ String.valueOf(replacementError.getMessage())
				);

				if (candidate != null) {
					try {
						candidate.quit();
					} catch (Exception ignored) {
					}
				}

				if (attempt < 3) {
					try {
						Thread.sleep(750L);
					} catch (InterruptedException interrupted) {
						Thread.currentThread().interrupt();
						throw new RuntimeException(
							"Interrupted while retrying browser coverage rebind",
							interrupted
						);
					}
				}
			}
		}

		if (replacementDriver == null) {
			if (lastReplacementError != null) {
				throw lastReplacementError;
			}
			throw new IllegalStateException(
				"Unable to create and bind replacement Chrome driver"
			);
		}

		if (oldDriver != null && oldDriver != replacementDriver) {
			if (!oldDriverBroken) {
				try {
					oldDriver.quit();
				} catch (Exception e) {
					System.out.println(
						"SELENIUM4_OLD_DRIVER_QUIT_WARNING | " + e
					);
				}
			} else {
				System.out.println(
					"SELENIUM4_OLD_DRIVER_QUIT_SKIPPED | "
					+ "reason=DRIVER_UNRESPONSIVE"
				);
			}
		}

		driver = replacementDriver;
		driverBroken = false;

		System.out.println(
			"SELENIUM4_BROWSER_RECYCLE_DONE | reason=" + reason
		);
	}

	private static void ensureDriverAvailableForStep() throws Exception {
		if (driverBroken) {
			throw new RuntimeException(
				"Driver session already marked broken; step skipped without WebDriver call"
			);
		}
	}

	@Rule
	public final TestWatcher coverageWatcher = new TestWatcher() {
		private String name(Description description) {
			return description.getClassName()
				+ "#"
				+ description.getMethodName();
		}

		@Override
		protected void starting(Description description) {
			/*
			 * The browser created in @BeforeClass is fresh for test000.
			 * With the default interval=1, every later test recycles the
			 * previous browser before coverage begins, so each JUnit test
			 * executes in its own ChromeDriver/CDP session.
			 */
			boolean batchRecycle = BROWSER_RECYCLE_EVERY > 0
				&& testsStarted > 0
				&& testsStarted % BROWSER_RECYCLE_EVERY == 0;

			if (driverBroken || batchRecycle) {
				recycleBrowser(driverBroken ? "DRIVER_RECOVERY" : "PER_TEST_ISOLATION");
			}

			try {
				jsCoverage.beginTest(name(description));
			} catch (RuntimeException coverageStartError) {
				driverBroken = true;
				recycleBrowser("COVERAGE_START_RECOVERY");
				jsCoverage.beginTest(name(description));
			}

			testsStarted++;
		}

		@Override
		protected void succeeded(Description description) {
			String testName = name(description);
			if (driverBroken) {
				jsCoverage.abandonTestAfterDriverFailure(
					testName,
					"PASSED_DRIVER_FAILURE"
				);
				return;
			}

			try {
				jsCoverage.endTest(testName, true);
			} catch (RuntimeException coverageError) {
				driverBroken = true;
				jsCoverage.abandonTestAfterDriverFailure(
					testName,
					"PASSED_COVERAGE_ERROR"
				);
				System.out.println(
					"SELENIUM4_COVERAGE_ERROR_RECOVERABLE | "
					+ testName + " | " + coverageError
				);
			}
		}

		@Override
		protected void failed(
				Throwable error,
				Description description) {
			String testName = name(description);
			markDriverBroken(error);

			if (driverBroken) {
				jsCoverage.abandonTestAfterDriverFailure(
					testName,
					"FAILED_DRIVER_FAILURE"
				);
				return;
			}

			try {
				jsCoverage.endTest(testName, false);
			} catch (RuntimeException coverageError) {
				driverBroken = true;
				jsCoverage.abandonTestAfterDriverFailure(
					testName,
					"FAILED_COVERAGE_ERROR"
				);
				error.addSuppressed(coverageError);
			}
		}

		@Override
		protected void skipped(
				AssumptionViolatedException error,
				Description description) {
			jsCoverage.abortTest(name(description), "SKIPPED");
		}
	};


	private void highlight(WebElement element) {
		
		if (!TESTCEPTION_VISUAL_HIGHLIGHT) return;
try {
			((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
				"arguments[0].scrollIntoView({block: 'center', inline: 'center'});" +
				"arguments[0].style.border='4px solid red';" +
				"arguments[0].style.backgroundColor='yellow';",
				element
			);
			adaptiveSleep(700);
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

		adaptiveSleep(1500);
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
		ensureDriverAvailableForStep();
	if (xpath == null || xpath.trim().isEmpty()) return;
		WebElement element = findVisibleElement(xpath);
		clickElementHard(element);
	}
	private void safeSaveButtonClick(String xpath) throws Exception {
		ensureDriverAvailableForStep();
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
			adaptiveSleep(1500);
			System.out.println("SAVE_HELPER_DONE_BY_ENTER");
			return;
		} catch (Exception e) {
			last = e;
		}

		try {
			WebElement form = driver.findElement(By.xpath("//form"));
			highlight(form);
			form.submit();
			adaptiveSleep(1500);
			System.out.println("SAVE_HELPER_DONE_BY_FORM_SUBMIT");
			return;
		} catch (Exception e) {
			last = e;
		}

		System.out.println("SAVE_HELPER_FAILED: " + xpath);
		if (last != null) throw last;
	}

	private void safeType(String xpath, String value) throws Exception {
		ensureDriverAvailableForStep();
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
			adaptiveSleep(500);
			element.clear();
			element.sendKeys(value);
		}

		adaptiveSleep(800);
	}

	private void safeSelect(String xpath, String value) throws Exception {
		ensureDriverAvailableForStep();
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

		adaptiveSleep(800);
	}


	@BeforeClass
	public static void oneTimeSetUp() throws Exception {
		driver = createChromeDriver();

		if (!(driver instanceof HasCdp)) {
			throw new IllegalStateException(
				"Active Chrome driver does not implement HasCdp"
			);
		}

		jsCoverage = Selenium4JsCoverage.fromEnvironment(
			(HasCdp) driver
		);
		jsCoverage.start();
		System.out.println(
			"SELENIUM4_BROWSER_RECYCLE_EVERY=" + BROWSER_RECYCLE_EVERY
		);
		driver.get(APP_URL);
	}

	@Before
	public void setUp() throws Exception {
		adaptiveSleep(250);
	}

	@Test()
	public void test000() throws Exception {
		System.out.println("SCENARIO_REASON: Test the main business entry point \"Create New Event\" from the landing page. This is the highest priority flow for expense splitting app - creating a new event with participants and transactions.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Create New Event | add_or_open:create new event");
			safeClick("//A[contains(normalize-space(.), 'Create New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Create New Event')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test001() throws Exception {
		System.out.println("SCENARIO_REASON: DOM_FALLBACK mode: All recorded transitions have been explored. Need to choose a meaningful untried DOM discovery candidate. The 'New Event' link (el_9) is a business action that creates a new event - this is a core business flow that should be tested. It's marked as DOM_DISCOVERY_CANDIDATE and hasn't been tried yet (el_11 was tried but that's a different element). This follows the priority to test Create New Event flows over static links.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test002() throws Exception {
		System.out.println("SCENARIO_REASON: Test the 'About' page navigation to verify informational content is accessible and functional, as it's a meaningful business-related link that hasn't been explored yet in DOM_FALLBACK mode.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | About | click:a:about");
			safeClick("//A[@title = 'About']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'About'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test003() throws Exception {
		System.out.println("SCENARIO_REASON: Test the \"Features\" link to explore application functionality documentation, which is a meaningful business-related action that hasn't been tested yet in DOM_FALLBACK mode.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Features | click:a:features");
			safeClick("//A[@title = 'Features']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Features'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test004() throws Exception {
		System.out.println("SCENARIO_REASON: Test the \"New Event\" business flow from the landing page. This is the main business entry point for creating an expense splitting event, which should lead to the event creation form where we can test the complete CRUD flow for events.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test005() throws Exception {
		System.out.println("SCENARIO_REASON: Test the \"Source Code\" link from the navigation menu to verify it opens the GitHub repository page, which is a meaningful business-related action (though lower priority than event creation). This follows DOM_FALLBACK exploration since all recorded transitions have been explored and we need to test remaining DOM discovery candidates.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Source | click:a:source");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/NAV[1]/DIV[1]/DIV[2]/UL[1]/LI[3]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/NAV[1]/DIV[1]/DIV[2]/UL[1]/LI[3]/A[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test006() throws Exception {
		System.out.println("SCENARIO_REASON: Test the \"Events\" navigation link to explore the main events listing page, which is a core business flow for viewing existing events and accessing event management features.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Events New Event Source Code Cowbell Labs ver. 1.0.0+9b243d38 | add_or_open:events new event source code cowbell labs ver. 1.0.0+9b243d38");
			safeClick("//DIV[contains(normalize-space(.), 'Events New Event Source Code Cowbell Labs ver. 1.0.0+9b243d38')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Events New Event Source Code Cowbell Labs ver. 1.0.0+9b243d38')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test007() throws Exception {
		System.out.println("SCENARIO_REASON: DOM_FALLBACK mode: All recorded transitions have been explored. Need to select a meaningful untried DOM_DISCOVERY_CANDIDATE that represents a business action. The \"SplittyPie Home Page\" link (el_1) is a navigation element that could lead to the main application interface and potentially reveal new business flows. This is a meaningful business navigation action that hasn't been tried yet.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | SplittyPie Home Page | click:a:splittypie home page");
			safeClick("//A[@title = 'SplittyPie Home Page']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'SplittyPie Home Page'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test008() throws Exception {
		System.out.println("SCENARIO_REASON: Test the 'Source Code' link in the footer to verify it opens the GitHub repository page. This is a DOM discovery action in DOM_FALLBACK mode, exploring external links after main business flows have been tested.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Source Code | click:a:source code");
			safeClick("//A[contains(normalize-space(.), 'Source Code')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Source Code')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test009() throws Exception {
		System.out.println("SCENARIO_REASON: Test the 'Cowbell Labs' link to explore external author/corporate page. This is a DOM discovery candidate that hasn't been tried yet and represents a meaningful external link that could lead to additional application context or information about the developers.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Cowbell Labs | click:a:cowbell labs");
			safeClick("//A[contains(normalize-space(.), 'Cowbell Labs')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Cowbell Labs')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test010() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team offsite");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Offsite");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test011() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test012() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test013() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test014() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test015() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test016() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test017() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test018() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test019() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test020() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test021() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Jhon | click:button:jhon");
			safeClick("//BUTTON[contains(normalize-space(.), 'Jhon')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Jhon')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test022() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Jane | click:button:jane");
			safeClick("//BUTTON[contains(normalize-space(.), 'Jane')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Jane')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test023() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | GvfxaaZl | click:button:gvfxaazl");
			safeClick("//BUTTON[contains(normalize-space(.), 'GvfxaaZl')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'GvfxaaZl')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test024() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test025() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test026() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test027() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test028() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/NAV[1]/DIV[1]/BUTTON[2]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/NAV[1]/DIV[1]/BUTTON[2] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test029() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test030() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Trip to Paris | click:a:trip to paris");
			safeClick("//A[contains(normalize-space(.), 'Trip to Paris')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Trip to Paris')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test031() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test032() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test033() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test034() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:charlie");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Charlie");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:gvfxaazl");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "GvfxaaZl");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state6.html -> state7.html | graph_gap_resume:state6.html->state7.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:trip to paris");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:jhon");
			safeType("//INPUT[@placeholder = 'Your name']", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:jane");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... Euro (EUR) United States dollar (USD) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... euro (eur) united states dollar (usd) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[3]/div[1]/div[1]/input[1]:rcttztrn");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1]", "RCTTztRN");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Save | commit:save");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[2]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state14.html -> state15.html | graph_gap_resume:state14.html->state15.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[contains(normalize-space(.), 'New Event')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'New Event')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:test event dom");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Test Event DOM");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:participant1");
			safeType("//INPUT[@placeholder = 'Your name']", "Participant1");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:participant2");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Participant2");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test035() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[3]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test036() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test037() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:weekend trip");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Weekend Trip");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test038() throws Exception {
		System.out.println("SCENARIO_REASON: No further executable action remained on this fanOut=0 state; continue with the next orphan Crawljax state.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME index.html -> state1.html | graph_gap_resume:index.html->state1.html");
			driver.get("http://localhost:4200/");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:4200/ | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | New Event | add_or_open:new event");
			safeClick("//A[@title = 'Create New Event']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@title = 'Create New Event'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | input:example: trip to barcelona:team dinner");
			safeType("//INPUT[@placeholder = 'Example: Trip to Barcelona']", "Team Dinner");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Example: Trip to Barcelona'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select currency... United States dollar (USD) Euro (EUR) Pound sterling (GBP) Polish złoty (PLN) Swiss franc (CHF) Czech koruna (CZK) Croatian kuna (HRK) Romanian leu (RON) Bulgari | select:select currency... united states dollar (usd) euro (eur) pound sterling (gbp) polish złoty (pln) swiss franc (chf) czech koruna (czk) croatian kuna (hrk) romanian leu (ron) bulgari:euro (eur)");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1]", "Euro (EUR)");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | input:your name:alice");
			safeType("//INPUT[@placeholder = 'Your name']", "Alice");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = 'Your name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | input:your friend's name:bob");
			safeType("//INPUT[@placeholder = \"Your friend's name\"]", "Bob");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@placeholder = \"Your friend's name\"] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Example: Trip to Barcelona | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[1]/input[1]:trip to paris");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "Trip to Paris");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[1]/div[1]/div[1]/input[1]:jhon");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1]", "Jhon");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Your friend's name | edge_replay:input:/html[1]/body[1]/div[1]/div[3]/main[1]/div[1]/div[1]/form[1]/div[1]/div[1]/div[3]/ul[1]/li[2]/div[1]/div[1]/input[1]:jane");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1]", "Jane");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add Participant | add_or_open:add participant");
			safeClick("//BUTTON[contains(normalize-space(.), 'Add Participant')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[contains(normalize-space(.), 'Add Participant')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Delete | crud_or_detail:delete");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[3]/MAIN[1]/DIV[1]/DIV[1]/FORM[1]/DIV[1]/DIV[1]/DIV[3]/UL[1]/LI[2]/DIV[1]/DIV[1]/SPAN[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@AfterClass
	public static void tearDown() throws Exception {
		RuntimeException coverageFailure = null;

		try {
			if (jsCoverage != null) {
				jsCoverage.closeAndWrite();
			}
		} catch (RuntimeException e) {
			coverageFailure = e;
		}

		if (driver != null) {
			if (driverBroken) {
				System.out.println(
					"SELENIUM4_DRIVER_QUIT_SKIPPED | reason=DRIVER_UNRESPONSIVE"
				);
			} else {
				try {
					driver.quit();
				} catch (Exception e) {
					System.out.println(
						"SELENIUM4_DRIVER_QUIT_WARNING | " + e
					);
				}
			}
		}

		if (coverageFailure != null) {
			throw coverageFailure;
		}
	}
}
