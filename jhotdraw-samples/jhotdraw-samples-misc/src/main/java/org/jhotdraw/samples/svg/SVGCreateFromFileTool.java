/*
 * @(#)ImageTool.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.samples.svg;

import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.Drawing;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.DrawingView;
import org.jhotdraw.draw.figure.CompositeFigure;
import org.jhotdraw.draw.figure.Figure;
import org.jhotdraw.draw.figure.ImageHolderFigure;
import org.jhotdraw.draw.io.InputFormat;
import org.jhotdraw.draw.tool.CreationTool;
import org.jhotdraw.samples.svg.io.SVGInputFormat;
import org.jhotdraw.samples.svg.io.SVGZInputFormat;

/**
 * A tool to create new figures from an input file. If the file holds a bitmap image, this tool
 * creates a SVGImageFigure. If the file holds a SVG or a SVGZ image, ths tool creates a
 * SVGGroupFigure.
 *
 * <p>Immediately, after the ImageTool has been activated, it opens a JFileChooser, letting the user
 * specify a file. The the user then performs the following mouse gesture:
 *
 * <ol>
 *   <li>Press the mouse button and drag the mouse over the DrawingView. This defines the bounds of
 *       the created Figure.
 * </ol>
 */
public class SVGCreateFromFileTool extends CreationTool {

  private static final long serialVersionUID = 1L;
  protected FileDialog fileDialog;
  protected JFileChooser fileChooser;
  protected CompositeFigure groupPrototype;
  protected ImageHolderFigure imagePrototype;
  protected boolean useFileDialog;

  public SVGCreateFromFileTool(ImageHolderFigure imagePrototype, CompositeFigure groupPrototype) {
    super(imagePrototype);
    this.groupPrototype = groupPrototype;
    this.imagePrototype = imagePrototype;
  }

  public SVGCreateFromFileTool(
      ImageHolderFigure imagePrototype,
      CompositeFigure groupPrototype,
      Map<AttributeKey<?>, Object> attributes) {
    super(imagePrototype, attributes);
    this.groupPrototype = groupPrototype;
    this.imagePrototype = imagePrototype;
  }

  public void setUseFileDialog(boolean newValue) {
    useFileDialog = newValue;
    if (useFileDialog) {
      fileChooser = null;
    } else {
      fileDialog = null;
    }
  }

  public boolean isUseFileDialog() {
    return useFileDialog;
  }

  @Override
  public void activate(DrawingEditor editor) {
    super.activate(editor);
    DrawingView view = getView();
    if (view == null) {
      return;
    }
    File file = chooseFile(view);
    if (file == null) {
      if (isToolDoneAfterCreation()) {
        fireToolDone();
      }
      return;
    }
    String fileName = file.getName().toLowerCase();
    boolean svg = fileName.endsWith(".svg");
    if (svg || fileName.endsWith(".svgz")) {
      loadSvg(file, view, svg);
    } else {
      loadImage(file, view);
    }
  }

  private File chooseFile(DrawingView view) {
    if (useFileDialog) {
      FileDialog dialog = getFileDialog();
      dialog.setVisible(true);
      String fileName = dialog.getFile();
      return fileName == null ? null : new File(dialog.getDirectory(), fileName);
    }
    JFileChooser chooser = getFileChooser();
    return chooser.showOpenDialog(view.getComponent()) == JFileChooser.APPROVE_OPTION
        ? chooser.getSelectedFile()
        : null;
  }

  private void loadSvg(File file, DrawingView view, boolean plainSvg) {
    prototype = groupPrototype.clone();
    new SwingWorker<Drawing, Void>() {
      @Override
      protected Drawing doInBackground() throws Exception {
        Drawing drawing = new DefaultDrawing();
        InputFormat input = plainSvg ? new SVGInputFormat() : new SVGZInputFormat();
        input.read(file.toURI(), drawing);
        return drawing;
      }

      @Override
      protected void done() {
        try {
          addSvgFigures(get());
        } catch (InterruptedException | ExecutionException ex) {
          handleLoadFailure(view, ex);
        }
      }
    }.execute();
  }

  private void addSvgFigures(Drawing drawing) {
    if (createdFigure == null) {
      CompositeFigure parent = (CompositeFigure) prototype;
      for (Figure figure : drawing.getChildren()) {
        parent.basicAdd(figure);
      }
    } else {
      CompositeFigure parent = (CompositeFigure) createdFigure;
      parent.willChange();
      for (Figure figure : drawing.getChildren()) {
        parent.add(figure);
      }
      parent.changed();
    }
  }

  private void loadImage(File file, DrawingView view) {
    prototype = imagePrototype;
    ImageHolderFigure loaderFigure = (ImageHolderFigure) prototype.clone();
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() throws Exception {
        loaderFigure.loadImage(file);
        return null;
      }

      @Override
      protected void done() {
        try {
          get();
          ImageHolderFigure target = (ImageHolderFigure)
              (createdFigure == null ? prototype : createdFigure);
          target.setImage(loaderFigure.getImageData(), loaderFigure.getBufferedImage());
        } catch (IOException ex) {
          showLoadError(view, ex);
        } catch (InterruptedException | ExecutionException ex) {
          handleLoadFailure(view, ex);
        }
      }
    }.execute();
  }

  private void handleLoadFailure(DrawingView view, Exception failure) {
    Logger.getLogger(SVGCreateFromFileTool.class.getName()).log(Level.SEVERE, null, failure);
    showLoadError(view, failure);
    getDrawing().remove(createdFigure);
    fireToolDone();
  }

  private void showLoadError(DrawingView view, Throwable failure) {
    JOptionPane.showMessageDialog(
        view.getComponent(), failure.getMessage(), null, JOptionPane.ERROR_MESSAGE);
  }

  @Override
  protected Figure createFigure() {
    if (prototype instanceof CompositeFigure) {
      // we must not apply default attributs to the composite figure,
      // because this would change the look of the figures that we
      // read from the SVG file.
      return prototype.clone();
    } else {
      return super.createFigure();
    }
  }

  private JFileChooser getFileChooser() {
    if (fileChooser == null) {
      fileChooser = new JFileChooser();
    }
    return fileChooser;
  }

  private FileDialog getFileDialog() {
    if (fileDialog == null) {
      fileDialog = new FileDialog(new Frame());
    }
    return fileDialog;
  }
}
