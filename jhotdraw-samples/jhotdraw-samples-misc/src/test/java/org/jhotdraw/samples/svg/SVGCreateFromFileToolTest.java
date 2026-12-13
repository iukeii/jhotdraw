package org.jhotdraw.samples.svg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.DefaultDrawingView;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.samples.svg.figures.SVGGroupFigure;
import org.jhotdraw.samples.svg.figures.SVGImageFigure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SVGCreateFromFileToolTest {
  @TempDir Path temp;

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void cancellingHonorsToolDoneSetting(boolean finish) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var tool = new TestTool(null);
      tool.setToolDoneAfterCreation(finish);
      tool.activate(editor());
      assertEquals(finish, tool.done);
      assertInstanceOf(SVGImageFigure.class, tool.getPrototype());
    });
  }

  @Test
  void loadsBitmapIntoTheImagePrototype() throws Exception {
    var source = temp.resolve("image.png");
    assertTrue(ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "png", source.toFile()));
    var tool = activate(source);
    awaitOnEventThread(() -> {
      var image = ((SVGImageFigure) tool.getPrototype()).getBufferedImage();
      return image != null && image.getWidth() == 3 && image.getHeight() == 2;
    });
  }

  private static DefaultDrawingEditor editor() {
    var editor = new DefaultDrawingEditor();
    var view = new DefaultDrawingView();
    view.setDrawing(new DefaultDrawing());
    editor.add(view);
    editor.setActiveView(view);
    return editor;
  }

  private static TestTool activate(Path source) throws Exception {
    var tools = new TestTool[1];
    SwingUtilities.invokeAndWait(() -> {
      tools[0] = new TestTool(source.toFile());
      tools[0].activate(editor());
    });
    return tools[0];
  }

  private static void awaitOnEventThread(BooleanSupplier condition) throws Exception {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
    var completed = new AtomicBoolean();
    do {
      SwingUtilities.invokeAndWait(() -> completed.set(condition.getAsBoolean()));
      if (completed.get()) {
        return;
      }
      Thread.sleep(20);
    } while (System.nanoTime() < deadline);
    assertTrue(completed.get(), "The file loader did not complete");
  }

  private static final class TestTool extends SVGCreateFromFileTool {
    private boolean done;

    TestTool(File file) {
      super(new SVGImageFigure(), new SVGGroupFigure());
      fileChooser = new JFileChooser() {
        @Override
        public int showOpenDialog(Component parent) {
          setSelectedFile(file);
          return file == null ? CANCEL_OPTION : APPROVE_OPTION;
        }
      };
    }

    @Override
    protected void fireToolDone() {
      done = true;
    }
  }
}
