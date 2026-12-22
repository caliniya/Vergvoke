package caliniya.vergevoke;

import arc.backend.sdl.*;

public class DesktopLauncher {
	public static void main(String[] arg) {
		new SdlApplication(new Vergevoke(), new SdlConfig() {
			{
				title = "Vergevoke";
				maximized = true;
				width = 900;
				height = 700;
			}
		});
	}
}
