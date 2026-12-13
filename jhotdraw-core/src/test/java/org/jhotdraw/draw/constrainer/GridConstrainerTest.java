package org.jhotdraw.draw.constrainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.geom.Point2D;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GridConstrainerTest {
  @ParameterizedTest
  @CsvSource({
    "NORTH,13,20", "SOUTH,13,60", "WEST,0,34", "EAST,20,34",
    "NORTH_WEST,0,20", "NORTH_EAST,20,20", "SOUTH_WEST,0,60", "SOUTH_EAST,20,60"
  })
  void translatesFromSnappedCoordinateOnlyOnMovingAxes(
      TranslationDirection direction, double expectedX, double expectedY) {
    var constrainer = new GridConstrainer(10, 20);
    var point = new Point2D.Double(13, 34);
    assertSame(point, constrainer.translatePoint(point, direction));
    assertEquals(new Point2D.Double(expectedX, expectedY), point);
  }

  @Test
  void rejectsMissingDirectionWithoutMutatingThePoint() {
    var point = new Point2D.Double(13, 34);
    var constrainer = new GridConstrainer(10, 20);
    assertThrows(NullPointerException.class, () -> constrainer.translatePoint(point, null));
    assertEquals(new Point2D.Double(13, 34), point);
  }
}
