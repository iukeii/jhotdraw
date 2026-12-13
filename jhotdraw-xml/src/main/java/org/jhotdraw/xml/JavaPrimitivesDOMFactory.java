/*
 * @(#)JavaPrimitivesDOMFactory.java
 *
 * Copyright (c) 2009-2010 The authors and contributors of JHotDraw.
 *
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.xml;

import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.lang.reflect.Array;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.regex.Matcher;

/**
 * {@code JavaPrimitivesDOMFactory} can be used to serialize Java primitive objects and {@link
 * DOMStorable} objects.
 *
 * <p>The following Java primitive types are supported. Object wrappers are automatically unwrapped
 * into their primitive types.
 *
 * <ul>
 *   <li>null
 *   <li>boolean
 *   <li>byte
 *   <li>short
 *   <li>char
 *   <li>int
 *   <li>long
 *   <li>float
 *   <li>double
 *   <li>string
 *   <li>enum
 *   <li>color (will be removed in a future revision of this class!)
 *   <li>font (will be removed in a future revision of this class!)
 * </ul>
 *
 * Arrays of primitive types are supported, by appending the word "Array" to a primitive type name.
 *
 * <p>You can add support for additional primitive types by overriding the methods {@code read} and
 * {@code write}.
 *
 * <p>In addition to the primitive types, this factory can store and read {@link DOMStorable}
 * objects. No mapping for {@link DOMStorable} class names is performed. For example, if a {@link
 * DOMStorable} object has the class name {@code com.example.MyClass}, then the DOM element has the
 * same name, that is: {@code &lt;com.example.MyClass&gt;}.
 *
 * <p>Since no mapping between DOM element names and {@link DOMStorable} class names is performed,
 * DOM's generated with JavaPrimitivesDOMFactory are not suited for long-term storage of objects.
 * This is because a DOM element can not be read back into an object, if the class name of the
 * object has changed.
 *
 * <p>You can implement a mapping by overriding the methods {@code getName}, {@code create}, {@code
 * getEnumName} and {@code getEnumValue}.
 */
public class JavaPrimitivesDOMFactory implements DOMFactory {

  private String escape(String name) {
    // Escape dollar characters by two full-stop characters
    name = name.replaceAll("\\$", "..");
    return name;
  }

  private String unescape(String name) {
    // Unescape dollar characters from two full-stop characters
    name = name.replaceAll("\\.\\.", Matcher.quoteReplacement("$"));
    return name;
  }

  private static final Map<Class<?>, String> PRIMITIVE_TAGS = Map.ofEntries(
      Map.entry(Boolean.class, "boolean"), Map.entry(Byte.class, "byte"),
      Map.entry(Character.class, "char"), Map.entry(Short.class, "short"),
      Map.entry(Integer.class, "int"), Map.entry(Long.class, "long"),
      Map.entry(Float.class, "float"), Map.entry(Double.class, "double"),
      Map.entry(String.class, "string"), Map.entry(byte[].class, "byteArray"),
      Map.entry(char[].class, "charArray"), Map.entry(short[].class, "shortArray"),
      Map.entry(int[].class, "intArray"), Map.entry(long[].class, "longArray"),
      Map.entry(float[].class, "floatArray"), Map.entry(double[].class, "doubleArray"));

  @Override
  public String getName(Object o) {
    if (o == null) {
      return "null";
    }
    if (o instanceof Color) {
      return "color";
    }
    if (o instanceof Font) {
      return "font";
    }
    if (o instanceof Enum<?>) {
      return "enum";
    }
    String tag = PRIMITIVE_TAGS.get(o.getClass());
    return tag == null ? escape(o.getClass().getName()) : tag;
  }

  @Override
  public Object createPrototype(String tagName) {
    String name = unescape(tagName);
    try {
      return Class.forName(name).getConstructor().newInstance();
    } catch (Exception ex) {
      throw new IllegalArgumentException("unable to instatiate instance from class " + name, ex);
    }
  }

  protected String getEnumName(Enum<?> o) {
    return escape(o.getClass().getName());
  }

  protected String getEnumValue(Enum<?> o) {
    return o.name();
  }

  @SuppressWarnings("unchecked")
  protected <E extends Enum<E>> Enum<E> createEnum(String name, String value) {
    name = unescape(name);
    Class<E> enumClass;
    try {
      enumClass = (Class<E>) Class.forName(name);
    } catch (ClassNotFoundException ex) {
      throw new IllegalArgumentException("Class not found for Enum with name:" + name);
    }
    if (enumClass == null) {
      throw new IllegalArgumentException("Enum name not known to factory:" + name);
    }
    return Enum.valueOf(enumClass, value);
  }

  @Override
  public void write(DOMOutput out, Object o) throws IOException {
    if (o == null) {
      return;
    }
    if (o instanceof DOMStorable) {
      LOG.warning("direct call of DOMOutput from JavaPrimitivesDOMFactory removed");
    } else if (o instanceof String || o instanceof Integer || o instanceof Long
        || o instanceof Double || o instanceof Float || o instanceof Boolean) {
      out.addText(o.toString());
    } else if (o instanceof Color c) {
      out.addAttribute("rgba", "#" + Integer.toHexString(c.getRGB()));
    } else if (o.getClass().isArray() && o.getClass().getComponentType().isPrimitive()) {
      writeArray(out, o);
    } else if (o instanceof Font f) {
      out.addAttribute("name", f.getName());
      out.addAttribute("style", f.getStyle());
      out.addAttribute("size", f.getSize());
    } else if (o instanceof Enum<?> e) {
      out.addAttribute("type", getEnumName(e));
      out.addText(getEnumValue(e));
    } else {
      throw new IllegalArgumentException("Unsupported object type:" + o);
    }
  }

  private void writeArray(DOMOutput out, Object array) throws IOException {
    String elementTag = array.getClass().getComponentType().getName();
    int length = Array.getLength(array);
    for (int i = 0; i < length; i++) {
      out.openElement(elementTag);
      write(out, Array.get(array, i));
      out.closeElement();
    }
  }

  private static final Logger LOG = Logger.getLogger(JavaPrimitivesDOMFactory.class.getName());

  @Override
  public Object read(DOMInput in) throws IOException {
    String tag = in.getTagName();
    if (tag == null) {
      throw unknownTag(null);
    }
    return switch (tag) {
      case "null" -> null;
      case "boolean" -> Boolean.valueOf(in.getText());
      case "byte" -> Byte.decode(in.getText());
      case "short" -> Short.decode(in.getText());
      case "int" -> Integer.decode(in.getText());
      case "long" -> Long.decode(in.getText());
      case "float" -> Float.parseFloat(in.getText());
      case "double" -> Double.parseDouble(in.getText());
      case "string" -> in.getText();
      case "enum" -> createEnum(in.getAttribute("type", (String) null), in.getText());
      case "color" -> new Color(in.getAttribute("rgba", 0xff));
      case "font" -> new Font(in.getAttribute("name", "Dialog"),
          in.getAttribute("style", 0), in.getAttribute("size", 0));
      case "byteArray" -> readArray(in, byte.class, Byte.class);
      case "shortArray" -> readArray(in, short.class, Short.class);
      case "intArray" -> readArray(in, int.class, Integer.class);
      case "longArray" -> readArray(in, long.class, Long.class);
      case "floatArray" -> readArray(in, float.class, Float.class);
      case "doubleArray" -> readArray(in, double.class, Double.class);
      default -> throw unknownTag(tag);
    };
  }

  private static <T> Object readArray(DOMInput in, Class<T> primitive, Class<T> boxed)
      throws IOException {
    int length = in.getElementCount();
    Object array = Array.newInstance(primitive, length);
    for (int i = 0; i < length; i++) {
      Array.set(array, i, Objects.requireNonNull(boxed.cast(in.readObject(i))));
    }
    return array;
  }

  private static IllegalArgumentException unknownTag(String tag) {
    return new IllegalArgumentException("unkown tagname " + tag + " --> is not registered");
  }
}
