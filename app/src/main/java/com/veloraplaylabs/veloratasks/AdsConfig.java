package com.veloraplaylabs.veloratasks;

/**
 * AdMob configuration.
 *
 * Real AdMob IDs for Velora Tasks (added 2026-12-18):
 *   App ID (in AndroidManifest.xml):
 *     ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
 *   Banner ad unit ID (below):
 *     ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
 *
 * Never click your own real ads - that can get the AdMob account banned.
 * For testing on your own device, use a test device / test ad unit.
 */
public final class AdsConfig {
    private AdsConfig() {}

    /** Real banner ad unit ID for Velora Tasks. */
    public static final String BANNER_AD_UNIT_ID =
            "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX";

    /** Set to false to hide the banner completely. */
    public static final boolean ADS_ENABLED = true;
}
