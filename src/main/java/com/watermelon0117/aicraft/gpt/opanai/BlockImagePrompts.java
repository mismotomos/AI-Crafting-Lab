package com.watermelon0117.aicraft.gpt.opanai;

/** Pixel-art instructions for generated block textures. */
final class BlockImagePrompts {
    private BlockImagePrompts() {}

    static String sheet(String name, BlockJudge.Plan plan) {
        return """
                Create a texture sheet for a Minecraft Java Edition mod block.
                Image canvas is square. In the central horizontal band draw exactly three equal square face textures,
                side-by-side in one row, touching edge-to-edge, no gaps, labels, frame, text or watermark.
                Left tile: top face. Middle tile: front face. Right tile: side face.
                Each tile must be a flat, straight-on texture, not an isometric cube, not a 3D render and not a scene.
                Design for a final crisp 16x16 pixel texture: use chunky color patches, deliberate pixel clusters,
                hard edges, limited palette and strong silhouette. No anti-aliasing, blur, smooth gradients or fine detail.
                Use transparent pixels only when the block is see-through; otherwise fully opaque.
                """
                + "\nBlock concept: " + name
                + "\nKind: " + plan.kind()
                + "\nDescription: " + plan.description()
                + "\nTop face: " + plan.top()
                + "\nFront face: " + plan.front()
                + "\nSide face: " + plan.side()
                + "\nAll three tiles belong to one coherent Minecraft block texture set.";
    }

    static String cross(String name, BlockJudge.Plan plan) {
        return """
                Create one isolated Minecraft Java Edition mod item sprite for a placeable plant or small block object.
                Crisp pixel art on a 16x16 grid, transparent background, bold chunky pixels, limited palette,
                hard pixel edges, recognizable silhouette. No perspective, no scene, no ground, no shadow,
                no UI, no lettering, no watermark, no anti-aliasing.
                The whole object is centered and fully visible.
                """
                + "\nObject: " + name
                + "\nAppearance: " + plan.description()
                + "\nAttachment: " + plan.attach()
                + "\nIf it stands below, base/stem touches the bottom of the sprite. If it hangs above, hanging point touches top.";
    }
}
