package megamiku.univgamedash;

import android.annotation.SuppressLint;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.sccomponents.gauges.gr001.GR001;
import com.sccomponents.gauges.gr002.GR002;
import com.sccomponents.gauges.gr004.GR004;
import com.sccomponents.gauges.gr011.GR011;
import com.sccomponents.gauges.gr019.GR019;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.text.DecimalFormat;
import java.util.Arrays;

public class DashboardActivity extends AppCompatActivity {

	private static final String TAG = "DashActivity";

	private static final int BUFFER_SIZE = 512;

	private GR001 rpmGauge;
	private GR004 speedGauge;
	private GR002 fuelGauge;
	private GR001 tempGauge;
	private GR011 boostGauge;

	private ImageView parkingLight;
	private ImageView lightsLight;
	private ImageView shiftUpLight;
	private ImageView turnSigLight;
	private ImageView engineLight;
	private ImageView espLight;
	private ImageView absLight;
	private ImageView oilPressureLight;
	private ImageView fuelTankLight;
	private ImageView batteryLight;

	private TextView fuelDisplay;

	private final VehicleInfoData infos = new VehicleInfoData();

	private final SpeedGaugeConfig[] configs = new SpeedGaugeConfig[]{
			new SpeedGaugeConfig(80, 10,1),
			new SpeedGaugeConfig(90, 10,1),
			new SpeedGaugeConfig(100, 10,1),
			new SpeedGaugeConfig(110, 10,2),
			new SpeedGaugeConfig(120, 10,2),
			new SpeedGaugeConfig(140, 20, 2),
			new SpeedGaugeConfig(160, 20, 2),
			new SpeedGaugeConfig(180, 20, 2),
			new SpeedGaugeConfig(200, 20, 5),
			new SpeedGaugeConfig(220, 20, 5),
			new SpeedGaugeConfig(240, 20, 5),
			new SpeedGaugeConfig(260, 20, 5),
			new SpeedGaugeConfig(280, 40, 5),
			new SpeedGaugeConfig(320, 40,5),
			new SpeedGaugeConfig(360, 40,5),
			new SpeedGaugeConfig(400, 40,5),
			new SpeedGaugeConfig(440, 40,10),
			new SpeedGaugeConfig(500, 50,10),
			new SpeedGaugeConfig(550, 50,10)
	};
	private int configCpt = 0;

	private final int[] fuelLiterMax = new int[] {
			25,
			30,
			35,
			40,
			45,
			50,
			55,
			60,
			65,
			70,
			75,
			80,
			85,
			90,
			95,
			100,
			470
	};

	private int currentFuelTankSize = 0;

	private int currentLayoutN = 5;

	private int[] dashlist = {
			R.layout.s25_dashboard,
			R.layout.s3_dashboard,
			R.layout.s4_dashboard,
			R.layout.s45_dashboard,
			R.layout.s5_dashboard,
			R.layout.s6_dashboard,
			R.layout.s7_dashboard,
			R.layout.s8_dashboard,
			R.layout.s9_dashboard,
			R.layout.s10_dashboard,
			R.layout.s11_dashboard,
			R.layout.s12_dashboard,
	};

	private void updateCurrentLayout() {
		changeLayout(dashlist[currentLayoutN]);
	}

	private void changeLayout(int layoutId) {
		synchronized (infos) {
			setContentView(layoutId);

			rpmGauge = findViewById(R.id.rpm_gauge);
			speedGauge = findViewById(R.id.speed_gauge);
			fuelGauge = findViewById(R.id.fuel_gauge);
			tempGauge = findViewById(R.id.temp_gauge);
			boostGauge = findViewById(R.id.boost_gauge);

			speedGauge.setMaxValue(configs[configCpt].maxSpeed);
			speedGauge.setMinorTicks(configs[configCpt].minTick);
			speedGauge.setMajorTicks(configs[configCpt].majTick);


			/*
			* 	private ImageView parkingLight;
	private ImageView oilPressureLight;
	private ImageView fuelTankLight;
	private ImageView batteryLight;
			* */

			parkingLight = findViewById(R.id.parking_light);
			lightsLight = findViewById(R.id.lights_light);
			turnSigLight = findViewById(R.id.turnsig_light);
			engineLight = findViewById(R.id.engine_light);
			espLight = findViewById(R.id.esp_light);
			oilPressureLight = findViewById(R.id.oil_light);
			fuelTankLight = findViewById(R.id.fuel_light);
			batteryLight = findViewById(R.id.battery_light);

			shiftUpLight = findViewById(R.id.shiftup_light);
			absLight = findViewById(R.id.abs_light);


			speedGauge.setOnClickListener((listener) -> {
				++configCpt;
				if (configCpt >= configs.length)
					configCpt = 0;
				speedGauge.setMaxValue(configs[configCpt].maxSpeed);
				speedGauge.setMinorTicks(configs[configCpt].minTick);
				speedGauge.setMajorTicks(configs[configCpt].majTick);
			});

			rpmGauge.setOnClickListener((listener) -> {
				if (currentLayoutN > 0) {
					--currentLayoutN;
					updateCurrentLayout();
				}
			});

			tempGauge.setOnClickListener((listener) -> {
				if (currentLayoutN < dashlist.length - 1) {
					++currentLayoutN;
					updateCurrentLayout();
				}
			});

			fuelDisplay = findViewById(R.id.fuelText);

			fuelDisplay.setOnClickListener((listener) -> {
				++currentFuelTankSize;
				if (currentFuelTankSize >= fuelLiterMax.length) {
					currentFuelTankSize = 0;
				}
			});
		}
	}

	// Un trop grand refresh rate ralentit l'affichage des indicateurs
	private final static long REFRESH_RATE = 1000L/10L;

	private boolean continueRefresh;
	private Thread refresherThread;
	@SuppressLint("SetTextI18n")
	private Runnable refresherRunnable = () -> {

		DecimalFormat formatter = new DecimalFormat("#0.00");

		while (continueRefresh) {
			try {
				Thread.sleep(REFRESH_RATE);
			} catch (InterruptedException e) {
				Log.e(TAG, "Data Refresher Thread: ", e);
				throw new RuntimeException(e);
			}

			runOnUiThread(() -> {

				try {
					synchronized (infos) {
						speedGauge.setValue((float) infos.speed);
						rpmGauge.setValue((float) (infos.rpm/100.0));
						boostGauge.setValue((float) infos.boost);
						tempGauge.setValue(infos.engineTemp);
						fuelGauge.setValue(infos.fuelLevelPercent);

						parkingLight.setImageResource(infos.parkingBrake ? R.drawable.ic_parking_light_on : R.drawable.ic_parking_light_off);
						lightsLight.setImageResource(infos.lights.resId);
						shiftUpLight.setImageResource(infos.shiftLight ? R.drawable.ic_shift_up_light_on : R.drawable.ic_shift_up_light_off);
						turnSigLight.setImageResource(infos.turnsig ? R.drawable.ic_turnsig_light_on : R.drawable.ic_turnsig_light_off);
						engineLight.setImageResource(infos.engineCheck.resId);
						espLight.setImageResource(infos.espLight ? R.drawable.ic_esp_light_on : R.drawable.ic_esp_light_off);
						absLight.setImageResource(infos.abslight ? R.drawable.ic_abs_light_on : R.drawable.ic_abs_light_off);
						oilPressureLight.setImageResource(infos.oilpressure ? R.drawable.ic_oilpressure_light_on : R.drawable.ic_oilpressure_light_off);
						fuelTankLight.setImageResource(infos.fuelTankLight ? R.drawable.ic_fuel_light_on : R.drawable.ic_fuel_light_off);
						batteryLight.setImageResource(infos.battery ? R.drawable.ic_battery_light_on : R.drawable.ic_battery_light_off);

						double currentFuel = infos.fuelLevelPercent * fuelLiterMax[currentFuelTankSize];
						fuelDisplay.setText(formatter.format(currentFuel) + " / " + fuelLiterMax[currentFuelTankSize]);
					}
				} catch (Throwable t) {
					Log.e(TAG, "Something thrown from the refresher thread: ", t);
					throw new RuntimeException(t);
				}
			});

		}

	};



	private Thread aquisitionThread;
	private Runnable aquisitionRunnable = () -> {

		DatagramSocket sock;
		byte[] recvBuffer = new byte[BUFFER_SIZE];
		try {
			sock = new DatagramSocket(4444);
		} catch (SocketException e) {
			Log.e(TAG, "Error while socket or inetaddress creation: ", e);
			return;
		}

		while (true) {
			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				Log.e(TAG, "Data Aquisition Thread,interrupted exception launched : ", e);
				throw new RuntimeException(e);
			}

			//Reception
			DatagramPacket recvPacket = new DatagramPacket(recvBuffer, recvBuffer.length);
			Log.i(TAG, "Rec: getting to receive packet");
			try {
				sock.receive(recvPacket);
			} catch (IOException e) {
				Log.e(TAG, "problem while receiving: ", e);
			}
			Log.i(TAG, "Rec: packet received");

			byte[] data = recvPacket.getData();

			synchronized (infos) {
				outGaugeDecode(data);
			}
			/*
			String s = new String(data, 0, recvPacket.getLength());
			Log.i(TAG, "Aquisition thread : received data => " + s);

			if (s.contains(";")) {
				String[] table = s.split(";");
				for(String info : table) {
					synchronized (infos) {
						decodeString(info);
					}
				}
			}*/
		}
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		changeLayout(R.layout.s6_dashboard);
	}

	@Override
	protected void onStart() {
		super.onStart();

		Log.i(TAG, "onStart: Starting the dashboard activity");
		continueRefresh = true;
		refresherThread = new Thread(refresherRunnable, "REFRESHER_THREAD");
		refresherThread.start();
		aquisitionThread = new Thread(aquisitionRunnable, "AQUISITION_THREAD");
		aquisitionThread.start();
	}

	@Override
	protected void onStop() {
		super.onStop();

		refresherThread.interrupt();
		aquisitionThread.interrupt();
	}

	private double lastLit = 1.f;
	private long lastTankMesure = 0;

	public void outGaugeDecode(byte[] data) {

		Log.d(TAG, "outGaugeDecode: data = " + Arrays.toString(data));

		boolean showTurboGauge = true;//(data[9] & 0x20) != 0;

		infos.speed = ByteBuffer.wrap(data,12,4).order(ByteOrder.LITTLE_ENDIAN).getFloat() * 3.6;
		infos.rpm = ByteBuffer.wrap(data,16,4).order(ByteOrder.LITTLE_ENDIAN).getFloat();
		if (showTurboGauge)
			infos.boost = ByteBuffer.wrap(data,20,4).order(ByteOrder.LITTLE_ENDIAN).getFloat();
		infos.fuelLevelPercent = ByteBuffer.wrap(data,28,4).order(ByteOrder.LITTLE_ENDIAN).getFloat();
		infos.engineTemp = ByteBuffer.wrap(data, 24, 4).order(ByteOrder.LITTLE_ENDIAN).getFloat();

		int bitthings = ByteBuffer.wrap(data, 44, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();

		infos.parkingBrake = ((bitthings & 4) != 0);
		infos.lights = ((bitthings & 2) != 0) ? VehicleInfoData.LightPosition.HIGH_BEAMS : VehicleInfoData.LightPosition.OFF;
		infos.fuelTankLight = infos.fuelLevelPercent < 0.25;
		infos.shiftLight = ((bitthings & 1) != 0);
		infos.espLight = ((bitthings & 16) != 0);
		infos.oilpressure = ((bitthings & 256) != 0);
		infos.battery = ((bitthings & 512) != 0);
		infos.turnsig = ((bitthings & 96) != 0);
		infos.abslight = ((bitthings & 1024) != 0);

		double consumePerLiter = 100.0 * (lastLit - infos.fuelLevelPercent) / (((double)(System.currentTimeMillis() - lastTankMesure)) / 60000);
		lastTankMesure = System.currentTimeMillis();
		Log.d(TAG , "PERCENT PER Min : " + consumePerLiter + " L / Min ");

		lastLit = infos.fuelLevelPercent;
		lastTankMesure = System.currentTimeMillis();
	}


	public void decodeString(String str) {
		if (str.contains(";"))
			throw new IllegalArgumentException("String isn't split correctly");

		if (!str.contains("="))
			throw new IllegalArgumentException("String doesn't contain '=' character");

		String label = str.substring(0, str.indexOf('=')).toLowerCase();
		String val = str.substring(str.indexOf('=')+1);

		switch (label) {
			case "speed":
				infos.speed = Double.valueOf(val);
				break;
			case "rpm":
			case "pwr":
				infos.rpm = Double.valueOf(val);
				break;
			case "handbrake":
				infos.parkingBrake = Boolean.valueOf(val);
				break;
			case "enginehealth":
				infos.engineCheck = VehicleInfoData.EngineDamageLevel.getDamageLevel(Integer.valueOf(val));
				break;
			case "lights":
				infos.lights = VehicleInfoData.LightPosition.getLightPosition(Integer.valueOf(val));
				break;
			case "fuel":
				infos.fuelLevelPercent = Double.valueOf(val);
				infos.fuelTankLight = infos.fuelLevelPercent < 0.25;
				break;
			case "boost":
				infos.boost = Double.valueOf(val);
				break;
			default:
				break;
		}
	}

	class SpeedGaugeConfig {
		public int maxSpeed;
		public int majTick;
		public int minTick;

		public SpeedGaugeConfig(int maxSpeed, int majTick, int minTick) {
			this.maxSpeed = maxSpeed;
			this.majTick = majTick;
			this.minTick = minTick;
		}
	}

}
