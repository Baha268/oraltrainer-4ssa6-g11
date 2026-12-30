package com.oraltrainer.simulationservice.service;

import com.oraltrainer.simulationservice.entity.NiveauCECRL;

/**
 * Correspondance indicative entre une note sur 20 et un niveau CECRL.
 */
public final class BaremeCecrl {

    private BaremeCecrl() {}

    public static NiveauCECRL niveau(double noteSur20) {
        if (noteSur20 >= 18.5) return NiveauCECRL.C2;
        if (noteSur20 >= 17) return NiveauCECRL.C1;
        if (noteSur20 >= 14.5) return NiveauCECRL.B2;
        if (noteSur20 >= 11) return NiveauCECRL.B1;
        if (noteSur20 >= 8) return NiveauCECRL.A2;
        return NiveauCECRL.A1;
    }
}
