package com.xpathfixer;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Alternative entry point: use ResilientBy.xpath() instead of By.xpath() when you want
 * auto-correction. Wrap your driver with ResilientWebDriver for full integration.
 *
 * Example:
 *   WebDriver driver = new ResilientWebDriver(new ChromeDriver());
 *   driver.findElement(ResilientBy.xpath("//button[@id='submit-btn']"));
 */
public final class ResilientBy {

    private ResilientBy() {}

    /**
     * Creates a By locator that will trigger XPath fixer when used with ResilientWebDriver.
     * For standard XPath, same as By.xpath() - the fixer is applied at findElement time.
     */
    public static By xpath(String xpath) {
        return By.xpath(xpath);
    }

    /**
     * Find element with auto-retry. Use when you have a plain WebDriver.
     */
    public static WebElement findWithRetry(WebDriver driver, String xpath) {
        return new XPathFixer().findWithRetry(driver, By.xpath(xpath));
    }

    /**
     * Find element with auto-retry using a By locator.
     */
    public static WebElement findWithRetry(WebDriver driver, By locator) {
        return new XPathFixer().findWithRetry(driver, locator);
    }
}
