package com.xpathfixer;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WrapsDriver;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * WebDriver wrapper that auto-corrects broken XPaths during execution.
 * When findElement fails, it tries alternative locators derived from the failed XPath.
 */
public class ResilientWebDriver implements WebDriver, TakesScreenshot, JavascriptExecutor, WrapsDriver {

    private final WebDriver delegate;
    private final XPathFixer fixer;

    public ResilientWebDriver(WebDriver delegate) {
        this.delegate = delegate;
        this.fixer = new XPathFixer();
    }

    public ResilientWebDriver(WebDriver delegate, XPathFixer fixer) {
        this.delegate = delegate;
        this.fixer = fixer;
    }

    /**
     * Find element - on failure, automatically tries corrected XPath alternatives.
     */
    @Override
    public WebElement findElement(By by) {
        try {
            WebElement element = delegate.findElement(by);
            return new ResilientWebElement(element, delegate, by, fixer);
        } catch (Exception e) {
            WebElement found = fixer.findWithRetry(delegate, by);
            return new ResilientWebElement(found, delegate, by, fixer);
        }
    }

    /**
     * Find elements - on failure, tries alternatives; returns empty list if none found.
     */
    @Override
    public List<WebElement> findElements(By by) {
        try {
            return delegate.findElements(by).stream()
                    .map(e -> new ResilientWebElement(e, delegate, by, fixer))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            try {
                WebElement first = fixer.findWithRetry(delegate, by);
                return List.of(new ResilientWebElement(first, delegate, by, fixer));
            } catch (Exception ex) {
                return List.of();
            }
        }
    }

    // Delegate all other WebDriver methods
    @Override
    public void get(String url) { delegate.get(url); }

    @Override
    public String getCurrentUrl() { return delegate.getCurrentUrl(); }

    @Override
    public String getTitle() { return delegate.getTitle(); }

    @Override
    public String getPageSource() { return delegate.getPageSource(); }

    @Override
    public void close() { delegate.close(); }

    @Override
    public void quit() { delegate.quit(); }

    @Override
    public Set<String> getWindowHandles() { return delegate.getWindowHandles(); }

    @Override
    public String getWindowHandle() { return delegate.getWindowHandle(); }

    @Override
    public TargetLocator switchTo() { return delegate.switchTo(); }

    @Override
    public Navigation navigate() { return delegate.navigate(); }

    @Override
    public Options manage() { return delegate.manage(); }

    @Override
    public <X> X getScreenshotAs(OutputType<X> target) {
        if (delegate instanceof TakesScreenshot ts) {
            return ts.getScreenshotAs(target);
        }
        throw new UnsupportedOperationException("Delegate does not support screenshots");
    }

    @Override
    public Object executeScript(String script, Object... args) {
        if (delegate instanceof JavascriptExecutor je) {
            return je.executeScript(script, args);
        }
        throw new UnsupportedOperationException("Delegate does not support JavaScript execution");
    }

    @Override
    public Object executeAsyncScript(String script, Object... args) {
        if (delegate instanceof JavascriptExecutor je) {
            return je.executeAsyncScript(script, args);
        }
        throw new UnsupportedOperationException("Delegate does not support JavaScript execution");
    }

    @Override
    public WebDriver getWrappedDriver() { return delegate; }

    /**
     * Get the underlying WebDriver for advanced use cases.
     */
    public WebDriver getDelegate() {
        return delegate;
    }

    /**
     * Get the XPathFixer for custom configuration.
     */
    public XPathFixer getFixer() {
        return fixer;
    }
}
