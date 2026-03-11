import com.xpathfixer.DomReader;
import com.xpathfixer.ResilientBy;
import com.xpathfixer.ResilientWebDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/**
 * Sample use case for Selenium XPath Auto-Fixer.
 *
 * Run: mvn exec:java -pl sample
 * (from selenium-xpath-fixer project root)
 *
 * Or with fat JAR on classpath:
 * java -cp "selenium-xpath-fixer-1.0.0-with-deps.jar;." SampleUseCase
 */
public class SampleUseCase {

    public static void main(String[] args) {
        // Use headless to avoid opening a window (set to false to see the browser)
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--disable-gpu", "--no-sandbox");

        WebDriver rawDriver = new ChromeDriver(options);
        WebDriver driver = new ResilientWebDriver(rawDriver);

        try {
            System.out.println("=== Sample 1: Google Search (ResilientWebDriver) ===\n");

            driver.get("https://www.google.com");

            // These XPaths might break if Google changes their DOM.
            // The fixer will try alternatives (e.g., contains(@class,'gLFyf'), text-based) if they fail.
            WebElement searchBox = driver.findElement(By.xpath("//textarea[@name='q']"));
            searchBox.sendKeys("Selenium automation");
            searchBox.submit();

            System.out.println("Page title after search: " + driver.getTitle());
            System.out.println("✓ Found search box and submitted (with auto-fix fallback)\n");

            // --- Sample 2: One-off retry with ResilientBy ---
            System.out.println("=== Sample 2: ResilientBy.findWithRetry ===\n");

            driver.get("https://example.com");

            // Simulate a "broken" XPath - example.com has a single h1, we use a strict XPath
            // that might fail; the fixer tries //h1, contains(), etc.
            WebElement heading = ResilientBy.findWithRetry(driver, "//h1[contains(text(),'Example')]");
            System.out.println("Heading text: " + heading.getText());
            System.out.println("✓ ResilientBy found element with fallback strategies\n");

            // --- Sample 3: DOM Reader for debugging ---
            System.out.println("=== Sample 3: DomReader (DOM summary) ===\n");

            DomReader dom = new DomReader(driver);
            String summary = dom.getDomSummary(2);
            System.out.println("DOM structure (depth 2):\n" + (summary != null ? summary.substring(0, Math.min(500, summary.length())) + "..." : "N/A"));
            System.out.println("\n✓ DomReader can help inspect structure when XPaths break\n");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            driver.quit();
        }

        System.out.println("Done. The XPath fixer automatically tries alternatives when locators fail.");
    }
}
