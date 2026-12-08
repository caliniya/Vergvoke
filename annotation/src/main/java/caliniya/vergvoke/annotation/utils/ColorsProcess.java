package caliniya.vergvoke.annotation.utils;

import java.util.*;

import javax.annotation.processing.*;
import javax.lang.model.*;
import javax.lang.model.element.*;

import com.squareup.javapoet.*;

import arc.util.anno.*;
import caliniya.vergvoke.annotation.Annotations.Colors;
import caliniya.vergvoke.annotation.Processor;
import caliniya.vergvoke.annotation.tool.*;

/**
 * {@code @Colors} 注解处理器：扫描标注类的所有 {@code public static} 的
 * {@code arc.graphics.Color} 字段，在 {@code caliniya.vergvoke.base.auto} 包生成
 * {@code AutoColors.load()}，把字段按名字注册进 {@code arc.graphics.Colors}。
 */
@AnnoProc
@SupportedSourceVersion(SourceVersion.RELEASE_17)
@SupportedAnnotationTypes("caliniya.vergvoke.annotation.Annotations.Colors")
public class ColorsProcess extends Processor {

    private static final String GEN_PKG = "caliniya.vergvoke.base.auto";
    private static final ClassName COLORS = ClassName.get("arc.graphics", "Colors");

    {
        maxRounds = 1;
    }

    @Override
    protected void process() throws Exception {
        // 收集所有 @Colors 类里的 public static Color 字段
        Map<String, AVar> fields = new LinkedHashMap<>();
        for (AType type : types(Colors.class)) {
            for (AVar f : type.fields()) {
                if (f.isStatic() && f.is(Modifier.PUBLIC) && f.typeName().equals("arc.graphics.Color")) {
                    fields.put(f.enclosingType().fullName() + "#" + f.name(), f);
                }
            }
        }

        if (fields.isEmpty()) {
            return;
        }

        MethodSpec.Builder load = MethodSpec.methodBuilder("load")
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC);
        for (AVar f : fields.values()) {
            ClassName owner = ClassName.get(f.enclosingType().packageName(), f.enclosingType().simpleName());
            load.addStatement("$T.put($S, $T.$N)", COLORS, f.name(), owner, f.name());
        }

        TypeSpec type = TypeSpec.classBuilder("AutoColor")
                .addModifiers(Modifier.PUBLIC)
                .addJavadoc("由 @Colors 注解自动生成的颜色注册表。\n")
                .addMethod(load.build())
                .build();

        JavaFile.builder(GEN_PKG, type).build().writeTo(filer);
        info("AutoColors generated: " + fields.size() + " colors");
    }
}
