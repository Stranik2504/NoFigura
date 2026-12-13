package org.figuramc.figura.utils;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.lwjgl.BufferUtils;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

public class FileTexture implements AutoCloseable {

    private final Identifier id;
    private final TextureResources resources;
    private boolean closed = false;

    private FileTexture(NativeImage image, Identifier id) {
        this.id = id;
        try (image) {
            this.resources = TextureResources.from2dImage(id::toString, image);
        }

        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(this.resources));
    }

    public static FileTexture of(Path path) throws IOException {
        String s = path.toString();
        Identifier resourceLocation = FiguraIdentifier.of("file/" + FiguraIdentifier.formatPath(s));
        return new FileTexture(readImage(path), resourceLocation);
    }

    public static NativeImage readImage(Path path) throws IOException {
        byte[] bytes = IOUtils.readFileBytes(path);
        ByteBuffer wrapper = BufferUtils.createByteBuffer(bytes.length);

        wrapper.put(bytes);
        wrapper.rewind();

        return NativeImage.read(wrapper);
    }

    public Identifier getLocation() {
        return id;
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            Minecraft.getInstance().getTextureManager().release(id);
            resources.close();
        }
    }
}
