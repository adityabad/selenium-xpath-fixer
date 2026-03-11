package com.xpathfixer;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Reads and analyzes the DOM to help find elements when XPaths break.
 * Can extract element info for debugging and alternative locator generation.
 */
public class DomReader {

    private final WebDriver driver;

    public DomReader(WebDriver driver) {
        this.driver = driver;
    }

    /**
     * Get all elements matching a tag name - useful for finding alternatives.
     */
    public List<WebElement> getElementsByTag(String tagName) {
        return driver.findElements(By.tagName(tagName));
    }

    /**
     * Find elements by partial text content (case-insensitive).
     */
    public List<WebElement> findElementsByPartialText(String text) {
        String safe = text.replace("'", "\\'");
        return driver.findElements(By.xpath("//*[contains(translate(text(),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'" + safe.toLowerCase() + "')]"));
    }

    /**
     * Find elements by partial attribute value.
     */
    public List<WebElement> findElementsByPartialAttribute(String attribute, String partialValue) {
        return driver.findElements(By.xpath("//*[contains(@" + attribute + ",'" + partialValue + "')]"));
    }

    /**
     * Get a simplified DOM representation for debugging (tag names and key attributes).
     */
    public String getDomSummary(int maxDepth) {
        return (String) ((JavascriptExecutor) driver).executeScript(
                "function summarize(node, depth, max) {" +
                "  if (depth > max) return '';" +
                "  var indent = '  '.repeat(depth);" +
                "  var tag = node.tagName ? node.tagName.toLowerCase() : '?';" +
                "  var id = node.id ? ' id=\"' + node.id + '\"' : '';" +
                "  var cls = node.className && typeof node.className === 'string' ? ' class=\"' + node.className.substring(0,50) + '\"' : '';" +
                "  var text = node.childNodes && node.childNodes[0] && node.childNodes[0].nodeType === 3 ? node.textContent.trim().substring(0,30) : '';" +
                "  var result = indent + '<' + tag + id + cls + (text ? '>' + text : '>') + '\\n';" +
                "  if (node.children && depth < max) {" +
                "    for (var i = 0; i < Math.min(node.children.length, 20); i++) {" +
                "      result += summarize(node.children[i], depth + 1, max);" +
                "    }" +
                "  }" +
                "  return result;" +
                "}" +
                "return summarize(document.body, 0, arguments[0]);",
                maxDepth);
    }

    /**
     * Find element by role (e.g., button, link) and accessible text.
     */
    public List<WebElement> findByRoleAndText(String role, String text) {
        String safe = text.replace("'", "\\'");
        return driver.findElements(By.xpath(
                "//" + role + "[contains(translate(text(),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'" + safe.toLowerCase() + "')]"));
    }

    /**
     * Get all interactive elements (buttons, links, inputs) that might match intent.
     */
    public List<WebElement> getInteractiveElements() {
        List<WebElement> elements = new ArrayList<>();
        elements.addAll(driver.findElements(By.tagName("button")));
        elements.addAll(driver.findElements(By.tagName("a")));
        elements.addAll(driver.findElements(By.tagName("input")));
        elements.addAll(driver.findElements(By.cssSelector("[role='button']")));
        elements.addAll(driver.findElements(By.cssSelector("[role='link']")));
        return elements;
    }
}
