package caliniya.vergevoke.annotation.ai;

import arc.util.anno.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.annotation.Processor;
import caliniya.vergevoke.annotation.tool.*;
import com.squareup.javapoet.*;

import javax.annotation.processing.*;
import javax.lang.model.*;
import javax.lang.model.element.*;
import java.util.*;

/** 为每个 {@link AIType} 类型生成一个无状态原型单例。 */
@AnnoProc
@SupportedSourceVersion(SourceVersion.RELEASE_17)
@SupportedAnnotationTypes("caliniya.vergevoke.annotation.Annotations.AIType")
public class AIProcessor extends Processor {

	private static final String GEN_PKG = "caliniya.vergevoke.base.auto";
	private static final ClassName BASE = ClassName.get("caliniya.vergevoke.type.ai", "AI");

	{
		maxRounds = 1;
	}

	@Override
	protected void process() throws Exception {
		List<AType> types = new ArrayList<>();
		for (AType type : types(AIType.class)) {
			if (type.isInterface() || type.isAbstract() || !type.isSubtypeOf("caliniya.vergevoke.type.ai.AI")) {
				error("@AIType must annotate a concrete AI subclass", type);
				continue;
			}
			if (!type.constructors().contains(c -> c.e.getModifiers().contains(Modifier.PUBLIC)
					&& c.e.getParameters().isEmpty())) {
				error("@AIType type must have a public no-argument constructor", type);
				continue;
			}
			types.add(type);
		}
		if (types.isEmpty()) {
			return;
		}

		TypeSpec.Builder result = TypeSpec.classBuilder("AIs")
				.addModifiers(Modifier.PUBLIC, Modifier.FINAL)
				.addJavadoc("由 @AIType 自动生成的 AI 原型单例注册表。\n")
				.addMethod(MethodSpec.constructorBuilder().addModifiers(Modifier.PRIVATE).build());
		for (AType type : types) {
			ClassName name = ClassName.get(type.packageName(), type.simpleName());
			String field = Character.toLowerCase(type.simpleName().charAt(0)) + type.simpleName().substring(1);
			result.addField(FieldSpec.builder(name, field, Modifier.PUBLIC, Modifier.STATIC, Modifier.FINAL)
					.initializer("new $T()", name).build());
		}
		JavaFile.builder(GEN_PKG, result.build()).build().writeTo(filer);
		info("AIs generated: " + types.size() + " AI types");
	}
}
