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


	// TESTCEPTION_PER_TEST_BACKEND_RESET_V1
	private void runPerTestReset(String testName) {
		String app = System.getenv("TESTCEPTION_APP");

		if (app == null || !"dimeshift".equalsIgnoreCase(app.trim())) {
			return;
		}

		String enabled = System.getenv("TESTCEPTION_PER_TEST_RESET");
		if (enabled != null && "false".equalsIgnoreCase(enabled.trim())) {
			System.out.println(
				"DIMESHIFT_DB_RESET_SKIPPED | test="
				+ testName
				+ " | reason=TESTCEPTION_PER_TEST_RESET=false"
			);
			return;
		}

		String suiteDir = System.getenv("TESTCEPTION_SUITE_DIR");
		if (suiteDir == null || suiteDir.trim().isEmpty()) {
			throw new IllegalStateException(
				"TESTCEPTION_SUITE_DIR is required for Dimeshift per-test reset"
			);
		}

		java.nio.file.Path resetScript =
			java.nio.file.Paths.get(
				suiteDir,
				"scripts",
				"reset-dimeshift-db.sh"
			);

		if (!java.nio.file.Files.isRegularFile(resetScript)) {
			throw new IllegalStateException(
				"Dimeshift per-test reset script not found: "
				+ resetScript
			);
		}

		System.out.println(
			"DIMESHIFT_PER_TEST_RESET_START | test=" + testName
		);

		try {
			Process process =
				new ProcessBuilder(
					"bash",
					resetScript.toAbsolutePath().toString()
				)
				.inheritIO()
				.start();

			int exitCode = process.waitFor();

			if (exitCode != 0) {
				throw new IllegalStateException(
					"Dimeshift backend reset failed for "
					+ testName
					+ " with exit code "
					+ exitCode
				);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new RuntimeException(
				"Dimeshift backend reset interrupted for "
					+ testName,
				e
			);
		} catch (java.io.IOException e) {
			throw new RuntimeException(
				"Could not execute Dimeshift backend reset for "
					+ testName,
				e
			);
		}

		System.out.println(
			"DIMESHIFT_PER_TEST_RESET_DONE | test=" + testName
		);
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
			runPerTestReset(name(description));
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
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test001() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test002() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test003() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:savings goal");
			safeType("//INPUT[@id = 'input_name']", "Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:1000");
			safeSelect("//SELECT[@id = 'input_start_currency']", "1000");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:1000");
			safeType("//INPUT[@id = 'input_goal_balance']", "1000");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Confirm and save | commit:confirm and save");
			safeClick("//BUTTON[@id = 'button_step2_save']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //BUTTON[@id = 'button_step2_save'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test004() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:savings goal");
			safeType("//INPUT[@id = 'input_name']", "Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:1000");
			safeType("//INPUT[@id = 'input_goal_balance']", "1000");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test005() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $440. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$440. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$440. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$440. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | input:describe expense and press enter to add:grocery shopping");
			safeType("//INPUT[@id = 'add_transaction_text']", "Grocery Shopping");
			findVisibleElement("//INPUT[@id = 'add_transaction_text']").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_text'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | input:transaction amount:50");
			safeType("//INPUT[@id = 'add_transaction_amount']", "50");
			findVisibleElement("//INPUT[@id = 'add_transaction_amount']").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_amount'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK |  | click:button:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/button[1]");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/BUTTON[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test006() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//DIV[contains(normalize-space(.), 'Add')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Add')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:new savings wallet");
			safeType("//INPUT[@id = 'input_name']", "New Savings Wallet");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test007() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//DIV[contains(normalize-space(.), 'Add')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Add')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state65.html -> state69.html | graph_gap_resume:state65.html->state69.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $410. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$410. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$410. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$410. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | input:describe expense and press enter to add:grocery shopping");
			safeType("//INPUT[@id = 'add_transaction_text']", "Grocery Shopping");
			findVisibleElement("//INPUT[@id = 'add_transaction_text']").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_text'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | input:transaction amount:50");
			safeType("//INPUT[@id = 'add_transaction_amount']", "50");
			findVisibleElement("//INPUT[@id = 'add_transaction_amount']").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_transaction_amount'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test008() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//DIV[contains(normalize-space(.), 'Add')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //DIV[contains(normalize-space(.), 'Add')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state65.html -> state69.html | graph_gap_resume:state65.html->state69.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test009() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set Goal | crud_or_detail:set goal");
			safeClick("//A[contains(normalize-space(.), 'Set Goal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Set Goal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state44.html -> state45.html | graph_gap_resume:state44.html->state45.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test010() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state16.html -> state17.html | graph_gap_resume:state16.html->state17.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | add_or_open:add");
			safeClick("//A[@id = 'add_wallet_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'add_wallet_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | input:name:personal");
			safeType("//INPUT[@id = 'input_name']", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Name | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:personal");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "Personal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Add | commit:add");
			safeClick("//INPUT[@id = 'add_wallet_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'add_wallet_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: NAVIGATE | GRAPH GAP RESUME state29.html -> state30.html | graph_gap_resume:state29.html->state30.html");
			driver.get("http://localhost:3000/wallets");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: NAVIGATE:http://localhost:3000/wallets | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | $0. 00 Hide Edit Manage Accesses Personal | crud_or_detail:$0. 00 hide edit manage accesses personal");
			safeClick("//A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), '$0. 00 Hide Edit Manage Accesses Personal')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Transaction amount | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[2]:20");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]", "20");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[2] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[2]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | set total to | click:a:set total to");
			safeClick("//A[@id = 'set_total_to_button']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[@id = 'set_total_to_button'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Describe expense and press Enter to add | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/form[1]/input[1]:transaction");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]", "transaction");
			findVisibleElement("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1]").sendKeys(Keys.ENTER);
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/FORM[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Total | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:500");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "500");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Set | commit:set");
			safeClick("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test011() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | input:plan name:my savings goal");
			safeType("//INPUT[@id = 'input_name']", "My Savings Goal");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_name'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_start_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_start_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | input:0.00:100");
			safeType("//INPUT[@id = 'input_goal_balance']", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_goal_balance'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | select:select currency united arab emirates dirham afghan afghani albanian lek armenian dram netherlands antillean guilder angolan kwanza argentine peso australian dollar aruban florin az:united states dollar");
			safeSelect("//SELECT[@id = 'input_goal_currency']", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //SELECT[@id = 'input_goal_currency'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Plan name | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[2]/div[1]/div[1]/div[2]/div[1]/div[1]/div[1]/input[1]:great plan");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1]", "great plan");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | 0.00 | edge_replay:input:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[1]/input[1]:100");
			safeType("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1]", "100");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[1]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[1]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: SELECT | Select Currency United Arab Emirates Dirham Afghan Afghani Albanian Lek Armenian Dram Netherlands Antillean Guilder Angolan Kwanza Argentine Peso Australian Dollar Aruban Florin Az | edge_replay:select:/html[1]/body[1]/div[1]/div[2]/div[3]/div[1]/div[3]/div[1]/div[1]/div[2]/div[1]/div[3]/div[2]/select[1]:united states dollar");
			safeSelect("/HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1]", "United States Dollar");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[2]/DIV[3]/DIV[1]/DIV[3]/DIV[1]/DIV[1]/DIV[2]/DIV[1]/DIV[3]/DIV[2]/SELECT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Home | click:a:home");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[1]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test012() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test013() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:testuser");
			safeType("//INPUT[@id = 'input_login']", "testuser");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:testuser@example.com");
			safeType("//INPUT[@id = 'input_email']", "testuser@example.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:securepassword123");
			safeType("//INPUT[@id = 'input_password']", "securePassword123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign Up | commit:sign up");
			safeClick("//INPUT[@id = 'registration_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'registration_modal_form_submit'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Wallets | crud_or_detail:wallets");
			safeClick("//A[contains(normalize-space(.), 'Wallets')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Wallets')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test014() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | × | click:button:×");
			safeClick("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/BUTTON[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[1]/BUTTON[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test015() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Goals | crud_or_detail:goals");
			safeClick("//A[contains(normalize-space(.), 'Goals')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Goals')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test016() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Restore your password | click:a:restore your password");
			safeClick("//A[contains(normalize-space(.), 'Restore your password')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Restore your password')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[6]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:foo@bar.com");
			safeType("//INPUT[@id = 'input_email']", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:foobar123");
			safeType("//INPUT[@id = 'input_password']", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:foo@bar.com");
			safeType("//INPUT[@id = 'input_login']", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:foobar123");
			safeType("//INPUT[@id = 'input_email']", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test017() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username or Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:adminadmin");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "adminadmin");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Restore your password | click:a:restore your password");
			safeClick("//A[contains(normalize-space(.), 'Restore your password')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Restore your password')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:foo@bar.com");
			safeType("//INPUT[@id = 'input_email']", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Restore | commit:restore");
			safeClick("//INPUT[@id = 'restore_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'restore_modal_form_submit'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test018() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[1]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[1]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[2]/input[1]:foo@bar.com");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | edge_replay:input:/html[1]/body[1]/div[3]/div[1]/div[1]/div[1]/div[2]/form[1]/fieldset[1]/div[3]/input[1]:foobar123");
			safeType("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1]", "foobar123");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[3]/INPUT[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("/HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: /HTML[1]/BODY[1]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/UL[1]/LI[7]/A[1] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username or Email | input:username or email:foo@bar.com");
			safeType("//INPUT[@id = 'input_username']", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_username'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | commit:sign in");
			safeClick("//INPUT[@id = 'signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'signin_modal_form_submit'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test019() throws Exception {
		System.out.println("SCENARIO_REASON: Testing the registration process on the Dimeshift app.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Register | commit:register");
			safeClick("//A[contains(normalize-space(.), 'Register')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Register')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username | input:username:foo@bar.com");
			safeType("//INPUT[@id = 'input_login']", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_login'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Email | input:email:qa test value");
			safeType("//INPUT[@id = 'input_email']", "QA Test Value");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_email'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test020() throws Exception {
		System.out.println("SCENARIO_REASON: Navigating to the Sign In page from the home page.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("//A[contains(normalize-space(.), 'Sign In')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Sign In')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("//A[contains(normalize-space(.), 'Sign In')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Sign In')] | " + e); markDriverBroken(e); }
	}

	@Test()
	public void test021() throws Exception {
		System.out.println("SCENARIO_REASON: Navigating to the Sign In page from the home page.");
		driver.get(APP_URL);
		adaptiveSleep(250);
		try {
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).clear();
			driver.findElement(By.xpath("//INPUT[@id='input_username']")).sendKeys("asd@asd.com");
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).clear();
			driver.findElement(By.xpath("/HTML[1]/BODY[1]/DIV[3]/DIV[1]/DIV[1]/DIV[1]/DIV[2]/FORM[1]/FIELDSET[1]/DIV[2]/INPUT[1]")).sendKeys("adminadmin");
			safeClick("//INPUT[@id='signin_modal_form_submit']");
			adaptiveSleep(250);
		} catch (Exception e) {}
		try {
			System.out.println("STEP: CLICK | Sign In | add_or_open:sign in");
			safeClick("//A[contains(normalize-space(.), 'Sign In')]");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //A[contains(normalize-space(.), 'Sign In')] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Username or Email | input:username or email:foo@bar.com");
			safeType("//INPUT[@id = 'input_username']", "foo@bar.com");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_username'] | " + e); markDriverBroken(e); }
		try {
			System.out.println("STEP: INPUT | Password | input:password:qa test value");
			safeType("//INPUT[@id = 'input_password']", "QA Test Value");
			adaptiveSleep(250);
		} catch (Exception e) { System.out.println("STEP_SKIPPED: //INPUT[@id = 'input_password'] | " + e); markDriverBroken(e); }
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
