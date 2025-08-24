package megamiku.univgamedash;

public class VehicleInfoData {

	public double speed;
	public double rpm;
	public double fuelLevelPercent;
	public double boost;

	public boolean fuelTankLight;
	public LightPosition lights = LightPosition.OFF;
	public EngineDamageLevel engineCheck = EngineDamageLevel.NONE;
	public boolean parkingBrake;

	public double engineTemp;

	public boolean shiftLight;
	public boolean espLight;
	public boolean oilpressure;
	public boolean battery;

	public boolean turnsig;
	public boolean abslight;

	enum LightPosition {
		OFF(R.drawable.ic_lights_light_off),
		ON(R.drawable.ic_lights_light_on),
		HIGH_BEAMS(R.drawable.ic_lights_light_high_beams);

		public final int resId;

		LightPosition(int resId) {
			this.resId = resId;
		}

		public static LightPosition getLightPosition(int val) {
			switch (val) {
				case 0:
					return OFF;
				case 1:
					return ON;
				case 2:
					return HIGH_BEAMS;
			}
			return OFF;
		}
	}

	enum EngineDamageLevel {
		NONE(R.drawable.ic_engine_light_off),
		MODERATE(R.drawable.ic_engine_light_on),
		CRITICAL(R.drawable.ic_engine_light_critical);

		public final int resId;

		EngineDamageLevel(int resVal) {
			this.resId = resVal;
		}

		public static EngineDamageLevel getDamageLevel(int val) {
			if (val >= 400)
				return NONE;
			if (val >= 100)
				return MODERATE;
			return CRITICAL;
		}
	}
}
