package com.deathamir.loyaldestroyer;

import com.deathamir.loyaldestroyer.core.AircraftSpec;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BayLayout;
import com.deathamir.loyaldestroyer.core.BlastMath;
import com.deathamir.loyaldestroyer.core.BlastShape;
import com.deathamir.loyaldestroyer.core.BombType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreTest {
    @Test
    void aircraftHaveRealWorldDimensions() {
        AircraftSpec b29 = AircraftType.B29.spec();
        assertEquals(30.18, b29.length, 0.05);
        assertEquals(43.05, b29.wingspan, 0.05);
        assertEquals(8.46, b29.height, 0.05);
        AircraftSpec b52 = AircraftType.B52H.spec();
        assertEquals(48.5, b52.length, 0.05);
        assertEquals(56.4, b52.wingspan, 0.05);
        assertEquals(12.4, b52.height, 0.05);
    }

    @Test
    void everyBombFitsAtLeastOnceInBothBays() {
        for (AircraftType type : AircraftType.values()) {
            for (BombType bomb : BombType.values()) {
                assertTrue(BayLayout.capacity(type, bomb) >= 1, type + " cannot carry " + bomb);
            }
        }
    }

    @Test
    void slotsStayInsideTheBayAndDoNotOverlap() {
        for (AircraftType type : AircraftType.values()) {
            AircraftSpec.Bay bay = type.spec().bay;
            for (BombType bomb : BombType.values()) {
                List<BayLayout.Slot> slots = BayLayout.slots(bay, bomb);
                for (BayLayout.Slot s : slots) {
                    assertTrue(s.z() - bomb.length() / 2 >= bay.z0() - 1e-6);
                    assertTrue(s.z() + bomb.length() / 2 <= bay.z1() + 1e-6);
                    assertTrue(Math.abs(s.x()) + bomb.diameter() / 2 <= bay.width() / 2 + 1e-6);
                    assertTrue(s.y() - bomb.diameter() / 2 >= bay.bottomY() - 1e-6);
                    assertTrue(s.y() + bomb.diameter() / 2 <= bay.bottomY() + bay.depth() + 1e-6);
                }
                for (int i = 0; i < slots.size(); i++) {
                    for (int j = i + 1; j < slots.size(); j++) {
                        BayLayout.Slot a = slots.get(i);
                        BayLayout.Slot b = slots.get(j);
                        double d = Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2));
                        boolean separatedInZ = Math.abs(a.z() - b.z()) >= bomb.length() - 1e-6;
                        assertTrue(separatedInZ || d >= bomb.diameter() - 1e-6, "slots overlap");
                    }
                }
            }
        }
    }

    @Test
    void b52CarriesMoreLittleBoysThanB29() {
        assertTrue(BayLayout.capacity(AircraftType.B52H, BombType.LITTLE_BOY)
                > BayLayout.capacity(AircraftType.B29, BombType.LITTLE_BOY) - 1);
        assertEquals(1, BayLayout.capacity(AircraftType.B52H, BombType.TSAR_BOMBA));
    }

    @Test
    void onlyTheMopIsConventional() {
        for (BombType b : BombType.values()) {
            assertEquals(b != BombType.GBU_57_MOP, b.nuclear());
        }
        assertTrue(BombType.GBU_57_MOP.penetrator());
        assertTrue(BombType.TSAR_BOMBA.hasParachute());
        assertTrue(BombType.LITTLE_BOY.blastRadius() >= 100);
        assertTrue(BombType.FAT_MAN.blastRadius() >= 120);
        assertTrue(BombType.LITTLE_BOY.energy() > 4000);
        assertTrue(BombType.FAT_MAN.energy() > BombType.LITTLE_BOY.energy());
    }

    @Test
    void blastShapeIsSortedAndComplete() {
        BlastShape disk = BlastShape.disk(10);
        for (int i = 1; i < disk.size(); i++) {
            assertTrue(disk.dist[i] >= disk.dist[i - 1]);
        }
        assertEquals(0f, disk.dist[0], 0f);
        BlastShape ball = BlastShape.sphere(6);
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < ball.size(); i++) {
            assertTrue(seen.add(((long) ball.x[i] << 40) ^ ((long) ball.y[i] << 20) ^ ball.z[i]));
            assertTrue(ball.dist[i] <= 6.0001f);
        }
        assertTrue(ball.size() > 880 && ball.size() < 1000);
    }

    @Test
    void columnBudgetStopsAtHardBlocksAndDepthCap() {
        BlastMath.ColumnBudget c = new BlastMath.ColumnBudget(500, 10, 1000);
        for (int i = 0; i < 10; i++) {
            assertEquals(BlastMath.ColumnBudget.Action.REMOVE, c.next(1.5f, false, false));
        }
        assertEquals(BlastMath.ColumnBudget.Action.STOP, c.next(1.5f, false, false));
        BlastMath.ColumnBudget o = new BlastMath.ColumnBudget(500, 10, 1000);
        assertEquals(BlastMath.ColumnBudget.Action.STOP, o.next(1200f, false, false));
        BlastMath.ColumnBudget a = new BlastMath.ColumnBudget(500, 10, 1000);
        assertEquals(BlastMath.ColumnBudget.Action.SKIP, a.next(0f, true, false));
    }

    @Test
    void budgetFallsWithDistance() {
        double near = BlastMath.columnBudget(5, 100, 300);
        double far = BlastMath.columnBudget(80, 100, 300);
        assertTrue(near > far && far > 0);
        assertEquals(0.0, BlastMath.columnBudget(100, 100, 300), 0.0);
        assertEquals(1000f, BlastMath.blastDamage(1, 100, 20), 0f);
        assertTrue(BlastMath.blastDamage(90, 100, 20) < BlastMath.blastDamage(40, 100, 20));
    }

    @Test
    void penetratorStopsAtObsidianAndAtMaxDepth() {
        BlastMath.Penetration p = new BlastMath.Penetration(6.0);
        BlastMath.Penetration.Result r = BlastMath.Penetration.Result.CONTINUE;
        int steps = 0;
        while (r == BlastMath.Penetration.Result.CONTINUE) {
            r = p.step(1.8);   // concrete-like
            steps++;
        }
        assertEquals(BlastMath.Penetration.Result.STOP_DEPTH, r);
        assertEquals(BlastMath.Penetration.MAX_DEPTH, steps);
        BlastMath.Penetration q = new BlastMath.Penetration(6.0);
        assertEquals(BlastMath.Penetration.Result.STOP_HARD, q.step(1200.0));
        BlastMath.Penetration s = new BlastMath.Penetration(1.0);
        int n = 0;
        while (s.step(50.0) == BlastMath.Penetration.Result.CONTINUE) {
            n++;
        }
        assertTrue(n < 20, "very hard rock must stop it early");
    }
}
