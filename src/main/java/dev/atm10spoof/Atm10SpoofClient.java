package dev.atm10spoof;

import dev.atm10spoof.handshake.NeoHandshake;
import java.util.concurrent.atomic.AtomicLong;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Atm10SpoofClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("atm10spoof");

	private static final AtomicLong DROPPED = new AtomicLong();

	/** True only while the current server has started a NeoForge or Forge handshake. */
	public static volatile boolean active;

	/** The user's own ViaFabricPlus version, saved while we override it. */
	private static Object previousVersion;

	/**
	 * Set just before a forced configuration finish: the server's registry data usually references
	 * modded registries this client doesn't have, so use the client's own registries instead.
	 */
	public static final java.util.concurrent.atomic.AtomicBoolean SKIP_NETWORK_REGISTRIES =
		new java.util.concurrent.atomic.AtomicBoolean();

	/** Set while we drive a configuration finish ourselves, so the pipeline handlers can be restored. */
	public static final java.util.concurrent.atomic.AtomicBoolean FORCE_PIPELINE_TRANSITION =
		new java.util.concurrent.atomic.AtomicBoolean();

	private static volatile long lastConfigurationPacket = System.currentTimeMillis();

	/** Keep-alives don't count: a stalled server keeps sending those. */
	public static void noteConfigurationPacket() {
		lastConfigurationPacket = System.currentTimeMillis();
	}

	public static long configurationIdleMillis() {
		return System.currentTimeMillis() - lastConfigurationPacket;
	}

	@Override
	public void onInitializeClient() {
		NeoHandshake.register();
		dev.atm10spoof.handshake.FmlHandshake.register();
		if (System.getProperty("atm10spoof.vfpVersion") != null) {
			net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(
				client -> forceViaFabricPlusVersion(System.getProperty("atm10spoof.vfpVersion")));
		}
		LOGGER.info("[ATM10 Spoof] Loaded");
	}

	/** Versions of the modded servers this mod can join. */
	private static final java.util.regex.Pattern VERSION = java.util.regex.Pattern.compile("\\d+\\.\\d+(\\.\\d+)*");

	/**
	 * Returns the modded-server version named by the server's ping ("1.21.1", "26.1.x", "1.7.10"),
	 * or null if this mod has no business changing ViaFabricPlus for that server.
	 */
	public static String managedVersion(String advertised) {
		java.util.regex.Matcher m = VERSION.matcher(advertised);
		while (m.find()) {
			String v = m.group();
			if (v.equals("1.21.1") || v.equals("26.1") || v.startsWith("26.1.") || v.equals("1.7.10")) {
				return v;
			}
		}
		return null;
	}

	/** Puts the user's own ViaFabricPlus version back after a modded server. */
	public static void restoreViaFabricPlusVersion() {
		if (previousVersion == null) {
			return;
		}
		try {
			Class<?> vfp = Class.forName("com.viaversion.viafabricplus.ViaFabricPlus");
			Object api = vfp.getMethod("api").invoke(null);
			Class<?> protocolVersion = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");
			api.getClass().getMethod("setTargetVersion", protocolVersion).invoke(api, previousVersion);
			previousVersion = null;
		} catch (Throwable t) {
			LOGGER.warn("[ATM10 Spoof] Couldn't restore the ViaFabricPlus version", t);
		}
	}

	public static void forceViaFabricPlusVersion(String wanted) {
		dev.atm10spoof.handshake.ChannelManifest.selectTarget(wanted);
		try {
			Class<?> vfp = Class.forName("com.viaversion.viafabricplus.ViaFabricPlus");
			Object api = vfp.getMethod("api").invoke(null);
			Class<?> protocolVersion = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");
			Object version = protocolVersion.getMethod("getClosest", String.class).invoke(null, wanted);
			if (version == null) {
				return; // passing null to ViaFabricPlus crashes the game
			}
			if (previousVersion == null) {
				previousVersion = api.getClass().getMethod("getTargetVersion").invoke(api);
			}
			api.getClass().getMethod("setTargetVersion", protocolVersion).invoke(api, version);
			LOGGER.info("[ATM10 Spoof] ViaFabricPlus target version set to {}", wanted);
		} catch (ClassNotFoundException e) {
			LOGGER.warn("[ATM10 Spoof] ViaFabricPlus isn't installed; install it and set the server version to {}", wanted);
		} catch (Throwable t) {
			LOGGER.warn("[ATM10 Spoof] Couldn't set the ViaFabricPlus target version", t);
		}
	}

	/** Logs a dropped packet: the first 200 in full, then every 500th so the log stays readable. */
	public static void logDropped(String where, Throwable cause) {
		long n = DROPPED.incrementAndGet();
		if (n <= 200) {
			LOGGER.warn("[ATM10 Spoof] Dropped unreadable packet #{} ({}): {}", n, where, rootMessage(cause));
		} else if (n % 500 == 0) {
			LOGGER.warn("[ATM10 Spoof] {} unreadable packets dropped so far (latest, {}): {}", n, where, rootMessage(cause));
		}
	}

	private static String rootMessage(Throwable t) {
		Throwable root = t;
		while (root.getCause() != null && root.getCause() != root) {
			root = root.getCause();
		}
		return root == t ? String.valueOf(t) : t.getClass().getSimpleName() + " <- " + root;
	}
}
