package de.einfachgame.techcoreplugin.block;

public enum Kind {
   GENERATOR,
   SOLAR,
   BATTERY,
   CABLE,
   CRUSHER,
   FURNACE,
   DECOR,
   CODE_CHEST,
   NUKE,
   DOOR,
   PIPE,
   WATER_PUMP,
   OIL_PUMP,
   OIL_SCANNER,
   STORAGE,
   REFINERY,
   GAS_PUMP,
   TERMINAL,
   ORE,
   REACTOR_PART,
   REACTOR_EMERGENCY,
   REACTOR_CONTROLLER,
   REACTOR_PORT,
   REACTOR_TURBINE,
   REACTOR_TERMINAL,
   GAS_PIPE,
   GAS_MACHINE,
   FUEL_GENERATOR,
   POWER_TERMINAL,
   POWER_METER,
   COMPUTER,
   NET_DEVICE,
   ATM,
   /** Funkmast (TechCore 1.4.0), Ordnungszahl 33. Neue Arten immer hinten anhängen (die Schalter unten rechnen mit Zahlen). */
   RADIO_TOWER;

   public boolean hasTile() {
      boolean var10000;
      switch (this.ordinal()) {
         case 3:
         case 6:
         case 10:
         case 17:
         case 18:
         case 19:
         case 20:
         case 24:
         case 25:
         case 28:
            var10000 = false;
            break;
         case 4:
         case 5:
         case 7:
         case 8:
         case 9:
         case 11:
         case 12:
         case 13:
         case 14:
         case 15:
         case 16:
         case 21:
         case 22:
         case 23:
         case 26:
         case 27:
         default:
            var10000 = true;
      }

      return var10000;
   }

   public boolean electric() {
      boolean var10000;
      switch (this.ordinal()) {
         case 0:
         case 1:
         case 2:
         case 3:
         case 4:
         case 5:
         case 11:
         case 12:
         case 13:
         case 15:
         case 23:
         case 26:
         case 27:
         case 30:
         case 31:
         case 33:
            var10000 = true;
            break;
         case 6:
         case 7:
         case 8:
         case 9:
         case 10:
         case 14:
         case 16:
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 22:
         case 24:
         case 25:
         case 28:
         case 29:
         default:
            var10000 = false;
      }

      return var10000;
   }

   public boolean fluid() {
      boolean var10000;
      switch (this.ordinal()) {
         case 10:
         case 11:
         case 12:
         case 14:
         case 15:
         case 16:
         case 22:
         case 23:
         case 25:
         case 26:
         case 27:
            var10000 = true;
            break;
         case 13:
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 24:
         default:
            var10000 = false;
      }

      return var10000;
   }
}
