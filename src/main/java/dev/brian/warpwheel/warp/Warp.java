package dev.brian.warpwheel.warp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** A saved teleport point. Pure data: no Minecraft game classes, so it is unit-testable. */
public record Warp(String name, String dimension, double x, double y, double z, float yRot, float xRot) {
	public static final Codec<Warp> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("name").forGetter(Warp::name),
			Codec.STRING.fieldOf("dimension").forGetter(Warp::dimension),
			Codec.DOUBLE.fieldOf("x").forGetter(Warp::x),
			Codec.DOUBLE.fieldOf("y").forGetter(Warp::y),
			Codec.DOUBLE.fieldOf("z").forGetter(Warp::z),
			Codec.FLOAT.fieldOf("yRot").forGetter(Warp::yRot),
			Codec.FLOAT.fieldOf("xRot").forGetter(Warp::xRot)
	).apply(i, Warp::new));

	public Warp withName(String newName) {
		return new Warp(newName, dimension, x, y, z, yRot, xRot);
	}
}
