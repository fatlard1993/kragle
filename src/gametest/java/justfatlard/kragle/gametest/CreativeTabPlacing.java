package justfatlard.kragle.gametest;

import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.CreativePlacing;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

/** The Kragle sits in Tools and Utilities straight after the lead, not in a tab of its own. */
public final class CreativeTabPlacing implements FabricClientGameTest {
	private static final String MOD_ID = "kragle";

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, MOD_ID, session -> CreativePlacing.check(session, MOD_ID)
			.after(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.LEAD, Main.KRAGLE)
			.verify());
		System.out.println("[kragle test] PASSED CreativeTabPlacing");
	}
}
