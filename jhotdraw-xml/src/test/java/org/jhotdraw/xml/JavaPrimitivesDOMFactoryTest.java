package org.jhotdraw.xml;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;

class JavaPrimitivesDOMFactoryTest {
  private final JavaPrimitivesDOMFactory factory = new JavaPrimitivesDOMFactory();

  @Test
  void preservesScalarTagsAndValues() throws IOException {
    assertEquals("null", factory.getName(null));
    assertNull(roundTrip(null));
    assertEquals("color", factory.getName(new DerivedColor()));
    assertEquals("font", factory.getName(new Font("Dialog", Font.BOLD, 12)));
    assertEquals("enum", factory.getName(Thread.State.RUNNABLE));

    for (Object value : new Object[] {
      true, 42, -55L, 3.25f, 4.5d, "a & b", Color.RED,
      new Font("Dialog", Font.BOLD, 12), Thread.State.RUNNABLE
    }) {
      assertEquals(value, roundTrip(value));
    }
  }

  @Test
  void preservesPrimitiveArrayPayloads() throws IOException {
    assertArrayEquals(new int[] {1, -3}, (int[]) roundTrip(new int[] {1, -3}));
    assertArrayEquals(new long[] {5}, (long[]) roundTrip(new long[] {5}));
    assertArrayEquals(new float[] {2.5f}, (float[]) roundTrip(new float[] {2.5f}));
    assertArrayEquals(new double[] {4.25}, (double[]) roundTrip(new double[] {4.25}));
    assertArrayEquals(new int[0], (int[]) roundTrip(new int[0]));
    assertArrayEquals(new byte[] {16}, (byte[]) read("<byteArray><byte>0x10</byte></byteArray>"));
    assertArrayEquals(new short[] {-3}, (short[]) read("<shortArray><short>-3</short></shortArray>"));
  }

  @Test
  void keepsLegacyReadWriteAsymmetry() throws IOException {
    assertEquals("byte", factory.getName((byte) 7));
    assertEquals("charArray", factory.getName(new char[0]));
    assertEquals("[Z", factory.getName(new boolean[0]));
    assertEquals((byte) 7, read("<byte>7</byte>"));
    assertEquals((short) 9, read("<short>9</short>"));
    for (Object value : new Object[] { (byte) 7, (short) 9, 'a', new byte[] {7},
        new short[] {9}, new char[] {'a'} }) {
      assertThrows(IllegalArgumentException.class, () -> factory.write(new JavaxDOMOutput(factory), value));
    }
    assertThrows(IllegalArgumentException.class, () -> read("<char>a</char>"));
    assertThrows(IllegalArgumentException.class, () -> read("<booleanArray/>"));
    assertThrows(ClassCastException.class, () -> read("<intArray><long>5</long></intArray>"));

    var out = new JavaxDOMOutput(factory);
    out.openElement("root");
    factory.write(out, new boolean[] {true});
    var xml = new StringWriter();
    out.save(xml);
    assertTrue(xml.toString().contains("<boolean>true</boolean>"));
  }

  @Test
  void arraysStillDispatchThroughAnOverriddenWriter() throws IOException {
    var customFactory = new JavaPrimitivesDOMFactory() {
      @Override
      public void write(DOMOutput out, Object value) throws IOException {
        if (value instanceof Integer number) {
          out.addText(Integer.toString(number + 1));
        } else {
          super.write(out, value);
        }
      }
    };
    var out = new JavaxDOMOutput(customFactory);
    out.openElement("intArray");
    customFactory.write(out, new int[] {2, 4});
    var xml = new StringWriter();
    out.save(xml);
    assertArrayEquals(new int[] {3, 5}, (int[]) read(xml.toString()));
  }

  private Object roundTrip(Object value) throws IOException {
    var out = new JavaxDOMOutput(factory);
    out.openElement(factory.getName(value));
    factory.write(out, value);
    var xml = new StringWriter();
    out.save(xml);
    return read(xml.toString());
  }

  private Object read(String xml) throws IOException {
    var in = new JavaxDOMInput(factory, new StringReader(xml));
    in.openElement(0);
    return factory.read(in);
  }

  private static final class DerivedColor extends Color {
    DerivedColor() {
      super(1, 2, 3);
    }
  }
}
