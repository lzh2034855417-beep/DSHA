package com.deepseekharness.app.ui;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Element;

/** 网页宿主的配置重建契约；不代替蓝牙键盘和真实 WebView 验收。 */
public class WebKeyboardConfigurationTest {
  private static Set<String> flags(String name) throws Exception {
    Path root = Path.of("").toAbsolutePath();
    while (root != null && !Files.isRegularFile(root.resolve("app/src/main/AndroidManifest.xml")))
      root = root.getParent();
    assertNotNull("必须定位生产清单", root);
    var factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    var nodes =
        factory
            .newDocumentBuilder()
            .parse(root.resolve("app/src/main/AndroidManifest.xml").toFile())
            .getElementsByTagName("activity");
    String ns = "http://schemas.android.com/apk/res/android";
    for (int i = 0; i < nodes.getLength(); i++) {
      Element node = (Element) nodes.item(i);
      if (name.equals(node.getAttributeNS(ns, "name")))
        return new HashSet<>(Arrays.asList(node.getAttributeNS(ns, "configChanges").split("\\|")));
    }
    throw new AssertionError("生产清单缺少宿主 " + name);
  }

  @Test
  public void hardwareKeyboardChangesStayInTheExistingWebHost() throws Exception {
    Set<String> actual = flags(".ui.WebPreviewActivity");
    assertTrue(
        "网页宿主必须处理硬件键盘三项变化", actual.containsAll(Set.of("keyboard", "keyboardHidden", "navigation")));
    assertTrue(
        actual.containsAll(
            Set.of("screenSize", "smallestScreenSize", "screenLayout", "orientation")));
  }

  @Test
  public void themeLanguageAndFontChangesStillUseRecreation() throws Exception {
    Set<String> actual = flags(".ui.WebPreviewActivity");
    for (String flag : Set.of("uiMode", "density", "fontScale", "locale", "layoutDirection"))
      assertFalse("不能顺带吞掉 " + flag, actual.contains(flag));
    Set<String> main = flags(".ui.MainActivity");
    assertFalse(main.contains("keyboard"));
    assertFalse(main.contains("keyboardHidden"));
    assertFalse(main.contains("navigation"));
  }
}
