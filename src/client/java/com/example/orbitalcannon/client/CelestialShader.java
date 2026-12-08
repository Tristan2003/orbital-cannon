package com.example.orbitalcannon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Optional, self-contained shader. Never register it with the mandatory startup shader cache. */
final class CelestialShader implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger("OrbitalCannon/CelestialShader");
    private static final Identifier SHADER = Identifier.fromNamespaceAndPath("orbitalcannon", "core/celestial_radiance");
    private CompiledRenderPipeline compiled;
    private boolean attempted;
    private String status = "waiting";

    // Call only on the render thread, after the encoder has been checked outside a render pass.
    CompiledRenderPipeline getOrCompile() {
        if (attempted) return compiled;
        attempted = true;
        try (ShaderSource source = new Source()) {
            RenderPipeline definition = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon", "pipeline/celestial_radiance_optional"))
                    .withVertexShader(SHADER).withFragmentShader(SHADER)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withCull(false)
                    .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                    .build();
            // Direct executor keeps source ownership and pipeline finalization on this safe render-thread phase.
            // This runs once per client renderer lifetime, not per frame.
            var pending = RenderSystem.getDevice().compilePipeline(definition, source, Runnable::run).join();
            if (pending == null || pending == CompiledRenderPipeline.Pending.NULL) {
                throw new IllegalStateException("RenderPearl returned no pending pipeline");
            }
            compiled = pending.finishCompile();
            if (compiled == null || compiled.isClosed()) throw new IllegalStateException("No usable compiled pipeline");
            status = "ready";
            LOG.info("Optional celestial radiance pipeline compiled; ready for draw");
        } catch (RuntimeException | IOException e) {
            if (compiled != null) {
                try { if (!compiled.isClosed()) compiled.close(); }
                catch (RuntimeException cleanup) { e.addSuppressed(cleanup); }
                compiled = null;
            }
            status = "compile failed; stock fallback";
            LOG.error("Optional celestial pipeline unavailable; using stock GLSL instead", e);
        }
        return compiled;
    }
    String status() { return status; }
    void disableAfterDrawFailure() {
        // Retain until renderer shutdown: the current frame may still reference this pipeline.
        status = "draw failed; stock fallback";
    }
    @Override public void close() {
        if (compiled != null) { if (!compiled.isClosed()) compiled.close(); compiled = null; }
        attempted = false;
        status = "waiting";
    }
    private static final class Source implements ShaderSource {
        private final String vertex = read("celestial_radiance.vsh");
        private final String fragment = read("celestial_radiance.fsh");
        Source() throws IOException {}
        private static String read(String name) throws IOException {
            // Bundled, self-contained shaders: resource packs cannot replace this optional program.
            try (InputStream in = CelestialShader.class.getResourceAsStream("/assets/orbitalcannon/shaders/core/" + name)) {
                if (in == null) throw new IOException("Missing shader " + name);
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        @Override public String getShader(Identifier id, ShaderType type) {
            if (!SHADER.equals(id)) throw new IllegalArgumentException("Unexpected shader " + id);
            return switch (type) { case VERTEX -> vertex; case FRAGMENT -> fragment; };
        }
        @Override public CachedIncludeSource getInclude(Identifier id) {
            return CachedIncludeSource.createError("Optional celestial shaders are self-contained: " + id);
        }
        @Override public void close() {}
    }
}
