package com.xpathfixer;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Analyzes broken XPaths and generates alternative locators to try.
 * Handles common XPath failure patterns: dynamic IDs, index shifts, attribute changes, etc.
 */
public class XPathFixer {

    private static final Pattern TAG_PATTERN = Pattern.compile("/([a-zA-Z][a-zA-Z0-9]*)(?:\\[|/|$)");
    private static final Pattern ATTR_PATTERN = Pattern.compile("@([a-zA-Z][a-zA-Z0-9-]*)\\s*=\\s*['\"]([^'\"]*)['\"]");
    private static final Pattern INDEX_PATTERN = Pattern.compile("\\[(\\d+)\\]");
    private static final Pattern TEXT_PATTERN = Pattern.compile("(?:text\\(\\)|normalize-space\\(\\))\\s*=\\s*['\"]([^'\"]*)['\"]");
    private static final Pattern CONTAINS_TEXT_PATTERN = Pattern.compile("contains\\(\\s*text\\(\\)\\s*,\\s*['\"]([^'\"]*)['\"]\\s*\\)");

    /**
     * Generate alternative locators when the original XPath fails.
     * Tries multiple strategies: relaxed attributes, removed indices, text-based, etc.
     */
    public List<By> generateAlternatives(String originalXPath) {
        List<By> alternatives = new ArrayList<>();

        // 1. Try removing index predicates - indices often shift
        String withoutIndices = removeIndices(originalXPath);
        if (!withoutIndices.equals(originalXPath)) {
            alternatives.add(By.xpath(withoutIndices));
        }

        // 2. Try converting @id='exact' to contains(@id,'partial')
        List<String> idVariants = relaxIdAttribute(originalXPath);
        for (String variant : idVariants) {
            alternatives.add(By.xpath(variant));
        }

        // 3. Try converting @class='exact' to contains(@class,'partial')
        List<String> classVariants = relaxClassAttribute(originalXPath);
        for (String variant : classVariants) {
            alternatives.add(By.xpath(variant));
        }

        // 4. Extract tag and try simple tag-based xpath
        String primaryTag = extractPrimaryTag(originalXPath);
        if (primaryTag != null && !primaryTag.isEmpty()) {
            alternatives.add(By.xpath("//" + primaryTag));
        }

        // 5. Try contains() for any attribute values (handles partial matches)
        List<String> containsVariants = convertToContains(originalXPath);
        for (String variant : containsVariants) {
            alternatives.add(By.xpath(variant));
        }

        // 6. Extract text and try text-based locator
        String textContent = extractTextContent(originalXPath);
        if (textContent != null && !textContent.trim().isEmpty()) {
            alternatives.add(By.xpath("//*[contains(text(),'" + escapeXPathString(textContent.trim()) + "')]"));
            alternatives.add(By.xpath("//*[contains(normalize-space(),'" + escapeXPathString(textContent.trim()) + "')]"));
        }

        // 7. Try CSS selector if we can extract meaningful attributes
        By cssBy = tryCssSelector(originalXPath);
        if (cssBy != null) {
            alternatives.add(cssBy);
        }

        // 8. Try by tag + any attribute we found
        String tagWithAttrs = buildTagWithRelaxedAttrs(originalXPath);
        if (tagWithAttrs != null) {
            alternatives.add(By.xpath(tagWithAttrs));
        }

        return alternatives;
    }

    /**
     * Find element using original locator, or try alternatives if it fails.
     */
    public WebElement findWithRetry(WebDriver driver, By originalLocator) {
        return findWithRetry(driver, originalLocator, null);
    }

    /**
     * Find element using original locator, or try alternatives if it fails.
     * If rootElement is provided, search within that scope.
     */
    public WebElement findWithRetry(WebDriver driver, By originalLocator, WebElement rootElement) {
        String xpath = locatorToXPath(originalLocator);
        if (xpath == null) {
            // Not an XPath locator - try as-is first
            return findElement(driver, originalLocator, rootElement);
        }

        try {
            return findElement(driver, originalLocator, rootElement);
        } catch (Exception e) {
            List<By> alternatives = generateAlternatives(xpath);
            for (By alt : alternatives) {
                try {
                    WebElement found = findElement(driver, alt, rootElement);
                    if (found != null) {
                        return found;
                    }
                } catch (Exception ignored) {
                    // Try next alternative
                }
            }
            throw new RuntimeException("Element not found with original XPath or any alternative. Original: " + xpath, e);
        }
    }

    private WebElement findElement(WebDriver driver, By locator, WebElement root) {
        if (root != null) {
            return root.findElement(locator);
        }
        return driver.findElement(locator);
    }

    private String locatorToXPath(By locator) {
        String str = locator.toString();
        if (str.startsWith("By.xpath: ")) {
            return str.substring("By.xpath: ".length()).trim();
        }
        return null;
    }

    private String removeIndices(String xpath) {
        return xpath.replaceAll("\\[\\d+\\]", "");
    }

    private List<String> relaxIdAttribute(String xpath) {
        List<String> result = new ArrayList<>();
        Matcher m = ATTR_PATTERN.matcher(xpath);
        while (m.find()) {
            if ("id".equals(m.group(1))) {
                String value = m.group(2);
                if (value.length() > 3) {
                    String partial = value.substring(0, Math.min(8, value.length() / 2));
                    result.add(xpath.replace("@" + m.group(1) + "='" + value + "'",
                            "contains(@" + m.group(1) + ",'" + escapeXPathString(partial) + "')"));
                }
            }
        }
        return result;
    }

    private List<String> relaxClassAttribute(String xpath) {
        List<String> result = new ArrayList<>();
        Matcher m = ATTR_PATTERN.matcher(xpath);
        while (m.find()) {
            if ("class".equals(m.group(1))) {
                String value = m.group(2);
                String[] classes = value.split("\\s+");
                for (String cls : classes) {
                    if (cls.length() > 2) {
                        result.add(xpath.replace("@" + m.group(1) + "='" + value + "'",
                                "contains(@" + m.group(1) + ",'" + escapeXPathString(cls) + "')"));
                        break;
                    }
                }
            }
        }
        return result;
    }

    private String extractPrimaryTag(String xpath) {
        Matcher m = TAG_PATTERN.matcher(xpath);
        String last = null;
        while (m.find()) {
            last = m.group(1);
        }
        return last;
    }

    private List<String> convertToContains(String xpath) {
        List<String> result = new ArrayList<>();
        Matcher m = ATTR_PATTERN.matcher(xpath);
        while (m.find()) {
            String attr = m.group(1);
            String value = m.group(2);
            if (value.length() > 2 && !"id".equals(attr) && !"class".equals(attr)) {
                String replacement = "contains(@" + attr + ",'" + escapeXPathString(value.substring(0, value.length() / 2 + 1)) + "')";
                String newXpath = xpath.replace("@" + attr + "='" + value + "'", replacement);
                if (!newXpath.equals(xpath)) {
                    result.add(newXpath);
                }
            }
        }
        return result;
    }

    private String extractTextContent(String xpath) {
        Matcher m = CONTAINS_TEXT_PATTERN.matcher(xpath);
        if (m.find()) return m.group(1);
        m = TEXT_PATTERN.matcher(xpath);
        if (m.find()) return m.group(1);
        return null;
    }

    private String buildTagWithRelaxedAttrs(String xpath) {
        String tag = extractPrimaryTag(xpath);
        if (tag == null) return null;
        StringBuilder sb = new StringBuilder("//").append(tag);
        Matcher m = ATTR_PATTERN.matcher(xpath);
        boolean first = true;
        while (m.find()) {
            String val = m.group(2);
            if (val == null || val.isEmpty()) continue;
            if (first) sb.append("[");
            else sb.append(" and ");
            int len = Math.min(5, val.length());
            sb.append("contains(@").append(m.group(1)).append(",'")
                    .append(escapeXPathString(val.substring(0, len))).append("')");
            first = false;
        }
        if (!first) sb.append("]");
        return first ? sb.toString() : sb.toString();
    }

    private By tryCssSelector(String xpath) {
        String tag = extractPrimaryTag(xpath);
        if (tag == null) return null;
        Matcher m = ATTR_PATTERN.matcher(xpath);
        StringBuilder css = new StringBuilder(tag);
        while (m.find()) {
            if ("id".equals(m.group(1))) {
                css.insert(0, "#").insert(1, m.group(2).replace(" ", "."));
                return By.cssSelector(css.toString());
            }
            if ("class".equals(m.group(1))) {
                css.append(".").append(m.group(2).trim().replace(" ", "."));
                return By.cssSelector(css.toString());
            }
        }
        return null;
    }

    private static String escapeXPathString(String s) {
        if (s.contains("'")) {
            return "concat('" + s.replace("'", "',\"'\",'") + "')";
        }
        return s;
    }
}
