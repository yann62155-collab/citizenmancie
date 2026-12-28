package fr.citizen.mancie.spell;

/** Ce que les autres joueurs doivent voir. */
public enum WingsState {
   OFF,
   ON,
   FLAP,
   HOVER,
   HOVER_END,
   CHARGE,
   CHARGE_END,
   TAKEOFF,
   /** Les ailes d'un dragon l'enveloppent, puis s'ouvrent d'un coup. */
   OPENING
}
