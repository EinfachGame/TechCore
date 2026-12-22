package de.einfachgame.kiezstory.map;

import de.einfachgame.kiezstory.map.build.Piece;
import de.einfachgame.kiezstory.map.structures.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Macht aus dem Stadtplan die Liste der Stücke, die gebaut werden:
 * erst Straßen, dann Mauer, dann alle Häuserblöcke (von der Mitte nach außen,
 * damit man beim Bauen zuerst das Zentrum sieht).
 */
public final class CityPlanner {

    private CityPlanner() {}

    public static List<Piece> plan(CityLayout layout) {
        List<Piece> pieces = new ArrayList<>();
        int n = layout.grid();
        for (int k = 0; k <= n; k++) pieces.add(new RoadPiece(k, true));
        for (int k = 0; k <= n; k++) pieces.add(new RoadPiece(k, false));
        for (int side = 0; side < 4; side++) pieces.add(new WallPiece(side));

        List<int[]> cells = new ArrayList<>();
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) cells.add(new int[]{x, z});
        double mid = (n - 1) / 2.0;
        cells.sort((a, b) -> Double.compare(
                Math.hypot(a[0] - mid, a[1] - mid), Math.hypot(b[0] - mid, b[1] - mid)));

        for (int[] c : cells) {
            Piece p = cellPiece(layout, c[0], c[1]);
            if (p != null) pieces.add(p);
        }
        return pieces;
    }

    public static Piece cellPiece(CityLayout layout, int cx, int cz) {
        District d = layout.district(cx, cz);
        int idx = layout.indexInGroup(cx, cz);
        return switch (d) {
            case ZENTRUM -> new PlazaCell(cx, cz, idx);
            case WERKSTATT -> new WorkshopCell(cx, cz);
            case TURM -> new KiezTowerCell(cx, cz);
            case BAUPLATZ -> new PlotCell(cx, cz, layout.plotCellNumber(cx, cz));
            case DOWNTOWN -> new DowntownCell(cx, cz);
            case WOHNEN -> new ResidentialCell(cx, cz);
            case INDUSTRIE -> new IndustryCell(cx, cz, idx);
            case PARK -> new ParkCell(cx, cz);
            case OELFELD -> new OilFieldCell(cx, cz, idx);
            case TANKSTELLE -> new GasStationCell(cx, cz);
            case KRAFTWERK -> new PowerPlantCell(cx, cz, idx);
            case MARKT -> new MarketCell(cx, cz);
            case RECHENZENTRUM -> new DataCenterCell(cx, cz, idx);
            case REAKTOR -> new ReactorCell(cx, cz, idx);
        };
    }
}
