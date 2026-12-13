package org.jhotdraw.gui.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import javax.swing.Action;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.AttributeKeys;
import org.jhotdraw.draw.action.AttributeAction;
import org.jhotdraw.draw.action.ColorIcon;
import org.jhotdraw.draw.action.DrawingAttributeAction;
import org.jhotdraw.draw.action.DrawingColorChooserAction;
import org.jhotdraw.draw.action.SelectionColorChooserAction;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.ResourceBundleUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ButtonFactoryTest {
  @ParameterizedTest
  @CsvSource({"false,false", "false,true", "true,false", "true,true"})
  void preservesPaletteItemsAndVariantSpecificActions(boolean drawing, boolean transparent)
      throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var editor = new DefaultDrawingEditor();
      var labels = ResourceBundleUtil.getBundle("org.jhotdraw.draw.Labels", Locale.ENGLISH);
      var palette = Arrays.asList(new ColorIcon(Color.RED, "red"), null,
          new ColorIcon(transparent ? new Color(0, 0, 0, 0) : Color.BLUE, "second"));
      var disposables = new ArrayList<Disposable>();
      var shape = new Rectangle2D.Double(1, 1, 4, 4);
      JPopupButton button;
      if (drawing) {
        button = ButtonFactory.createDrawingColorButton(editor, AttributeKeys.FILL_COLOR, palette,
            2, "attribute.fillColor", labels, null, shape, disposables);
      } else {
        button = ButtonFactory.createSelectionColorButton(editor, AttributeKeys.FILL_COLOR, palette,
            2, "attribute.fillColor", labels, null, shape, disposables);
      }
      var menu = button.getPopupMenu();
      assertEquals(2, button.getColumnCount());
      assertFalse(button.isFocusable());
      assertSame(button.getIcon(), button.getDisabledIcon());
      assertEquals(transparent ? 4 : 5, menu.getComponentCount());
      assertInstanceOf(JPanel.class, menu.getComponent(1));
      var first = ((JMenuItem) menu.getComponent(0)).getAction();
      assertEquals("red", first.getValue(Action.SHORT_DESCRIPTION));
      assertEquals(drawing ? DrawingAttributeAction.class : AttributeAction.class, first.getClass());
      assertSame(first, disposables.get(0));
      if (!transparent) {
        var noColor = ((JMenuItem) menu.getComponent(3)).getAction();
        assertEquals(labels.getToolTipTextProperty("attribute.color.noColor"),
            noColor.getValue(Action.SHORT_DESCRIPTION));
      }
      var chooser = ((JMenuItem) menu.getComponent(menu.getComponentCount() - 1)).getAction();
      assertEquals(drawing ? DrawingColorChooserAction.class : SelectionColorChooserAction.class, chooser.getClass());
      assertEquals(labels.getToolTipTextProperty("attribute.color.colorChooser"),
          chooser.getValue(Action.SHORT_DESCRIPTION));
      assertEquals(drawing ? "color" : labels.getToolTipTextProperty("attribute.color.colorChooser"),
          chooser.getValue(Action.NAME));
      assertSame(chooser, disposables.get(disposables.size() - 2));
      disposables.forEach(Disposable::dispose);
    });
  }
}
