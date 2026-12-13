package caliniya.vergvoke;

import java.io.*;
import java.nio.charset.*;
import java.text.*;
import java.util.*;

import static arc.Core.*;
import arc.assets.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.math.geom.*;
import arc.scene.*;
import arc.util.Log.LogHandler;
import arc.util.*;
import arc.util.viewport.*;
import caliniya.vergvoke.core.*;
import caliniya.vergvoke.io.*;
import caliniya.vergvoke.ui.*;
import caliniya.vergvoke.ui.windows.*;

public class Init {

    public static boolean android = app.isAndroid();
    public static boolean desktop = app.isDesktop();

    public static Locale locale = Locale.getDefault();

    @SuppressWarnings("unused")
    public static void init() {

        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        System.setOut(out);

        // assert false : "Assert！";
        settings.setAppName("Vergvoke");

        if (desktop) {
            // 数据目录：<程序目录>/data（便携）；装到只读位置时回退用户目录
            DataPaths.apply();

            try {
                Writer writer = settings.getDataDirectory().child("log.txt").writer(false);
                LogHandler originalLogger = Log.logger;
                // 要过滤的标签列表(它们太多了而且一般没有用)
                String[] filteredTags = {"AndroidGraphics", "GL30"};

                // 定义时间格式
                SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

                Log.level = Log.LogLevel.info;

                Log.logger = (level, text) -> {
                    if (Log.level != Log.LogLevel.debug) {
                        // 直接进行过滤检查
                        for (String tag : filteredTags) {
                            if (text.matches("\\[" + tag + "\\].*")) {
                                return;
                            }
                        }
                    }

                    originalLogger.log(level, text);
                    try {
                        // 获取当前时间
                        String timestamp = dateFormat.format(new Date());

                        writer.write(
                                "["
                                + timestamp
                                + "] ["
                                + Character.toUpperCase(level.name().charAt(0))
                                + "] "
                                + Log.removeColors(text)
                                + "\n");
                        writer.flush();
                    }
                    catch (Exception e) {
                        e.printStackTrace();
                    }
                };
            }
            catch (Exception e) {
                // 只能这么做了
                Log.err(e);
            }
            // Log.level = Log.LogLevel.info;
            Log.info("Start-Desktop");
            Log.info("Log Level :" + Log.level);
        }

        // 基本平台信息
        Log.info("Graphics init");
        Log.info("[GL] Version:" + graphics.getGLVersion());
        long ram = Runtime.getRuntime().maxMemory();
        boolean gb = ram >= 1024 * 1024 * 1024;
        Log.info(
                "[RAM] Available: @ @",
                Strings.fixed(gb ? ram / 1024f / 1024 / 1024f : ram / 1024f / 1024f, 1),
                gb ? "GB" : "MB");

        bundle = I18NBundle.createBundle(files.internal("language/language"), locale);
        assets = new AssetManager();
        camera = new Camera();
        UI.camera = new Camera();
        UI.vport = new ScreenViewport(UI.camera);
        Render.it = new Render();
        Render.it.init();
        scene = new Scene(UI.vport) {
            private final Vec2 touchPos = new Vec2();

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, KeyCode button) {
                screenToStageCoordinates(touchPos.set(screenX, screenY));
                Window.unfocusOutside(hit(touchPos.x, touchPos.y, true));
                return super.touchDown(screenX, screenY, pointer, button);
            }
        };
        batch = new SpriteBatch();
        input.addProcessor(scene);
        Log.info("inited basic system");

        assets.load("sprites/white.png", Texture.class);
        assets.finishLoading();
        // 在这里阻塞加载让加载界面能用
        atlas = new TextureAtlas();
        TextureAtlas.AtlasRegion white = new TextureAtlas.AtlasRegion(assets.get("sprites/white.png"), 1, 1, 1, 1);
        white.name = "white";
        atlas.getRegionMap().put("white", white);

        scene.resize(graphics.getWidth(), graphics.getHeight());
        UI.Loading(0f);

        Fonts.initFont();
        Fonts.loadFonts();
        assets.load("sprites/sprites.aatls", TextureAtlas.class);

    }
}
