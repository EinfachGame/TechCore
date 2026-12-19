package de.einfachgame.techcoreplugin.fluid;

public enum FluidType {
   WATER("Wasser"),
   STEAM("Dampf"),
   OIL("Rohöl"),
   GASOLINE("Benzin"),
   DIESEL("Diesel"),
   LUBRICANT("Schmieröl"),
   NATURAL_GAS("Erdgas"),
   INDUSTRIAL_GAS("Industriegas"),
   FUEL_GAS("Brenngas"),
   LPG("Flüssiggas");

   public final String label;

   public boolean isGas() {
      return this == STEAM || this == NATURAL_GAS || this == INDUSTRIAL_GAS || this == FUEL_GAS || this == LPG;
   }

   private FluidType(String label) {
      this.label = label;
   }
}
