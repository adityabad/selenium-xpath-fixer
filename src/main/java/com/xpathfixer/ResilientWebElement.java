package com.xpathfixer;

import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WrapsElement;

import java.util.List;
import java.util.stream.Collectors;

/**
 * WebElement wrapper that re-finds the element on stale reference using the cached locator.
 * Child findElement calls also use the XPath fixer for resilience.
 */
public class ResilientWebElement implements WebElement, WrapsElement {

    private WebElement delegate;
    private final WebDriver driver;
    private final By locator;
    private final XPathFixer fixer;

    public ResilientWebElement(WebElement delegate, WebDriver driver, By locator, XPathFixer fixer) {
        this.delegate = delegate;
        this.driver = driver;
        this.locator = locator;
        this.fixer = fixer;
    }

    private WebElement ensureFresh() {
        try {
            delegate.isDisplayed(); // Trigger stale check
            return delegate;
        } catch (Exception e) {
            delegate = fixer.findWithRetry(driver, locator);
            return delegate;
        }
    }

    @Override
    public WebElement findElement(By by) {
        try {
            return new ResilientWebElement(ensureFresh().findElement(by), driver, by, fixer);
        } catch (Exception e) {
            WebElement found = fixer.findWithRetry(driver, by, ensureFresh());
            return new ResilientWebElement(found, driver, by, fixer);
        }
    }

    @Override
    public List<WebElement> findElements(By by) {
        try {
            return ensureFresh().findElements(by).stream()
                    .map(e -> new ResilientWebElement(e, driver, by, fixer))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            try {
                WebElement first = fixer.findWithRetry(driver, by, ensureFresh());
                return List.of(new ResilientWebElement(first, driver, by, fixer));
            } catch (Exception ex) {
                return List.of();
            }
        }
    }

    @Override
    public void click() { ensureFresh().click(); }

    @Override
    public void submit() { ensureFresh().submit(); }

    @Override
    public void sendKeys(CharSequence... keysToSend) { ensureFresh().sendKeys(keysToSend); }

    @Override
    public void clear() { ensureFresh().clear(); }

    @Override
    public String getTagName() { return ensureFresh().getTagName(); }

    @Override
    public String getAttribute(String name) { return ensureFresh().getAttribute(name); }

    @Override
    public boolean isSelected() { return ensureFresh().isSelected(); }

    @Override
    public boolean isEnabled() { return ensureFresh().isEnabled(); }

    @Override
    public String getText() { return ensureFresh().getText(); }

    @Override
    public boolean isDisplayed() { return ensureFresh().isDisplayed(); }

    @Override
    public org.openqa.selenium.Point getLocation() { return ensureFresh().getLocation(); }

    @Override
    public org.openqa.selenium.Dimension getSize() { return ensureFresh().getSize(); }

    @Override
    public org.openqa.selenium.Rectangle getRect() { return ensureFresh().getRect(); }

    @Override
    public String getCssValue(String propertyName) { return ensureFresh().getCssValue(propertyName); }

    @Override
    public <X> X getScreenshotAs(OutputType<X> outputType) { return ensureFresh().getScreenshotAs(outputType); }

    @Override
    public WebElement getWrappedElement() { return delegate; }
}
