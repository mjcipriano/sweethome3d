# OpenGL renderer of the 3D view

The 3D view of a home can be drawn by an OpenGL renderer instead of Java 3D.
Java 3D stays the default; the renderer is an option.

## Choosing the renderer

- **3D view > Use OpenGL renderer (experimental)** switches the 3D view of the
  home at once and is remembered for the next homes and sessions.
- **3D view > OpenGL renderer quality** has three options, applied at once and
  remembered:
  - **Smooth edges (antialiasing)**, on by default: 4 samples per pixel.
  - **Shadows**, off by default: objects cast soft shadows.
  - **Soft shading in corners (ambient occlusion)**, off by default: corners
    and surfaces close to an other one are darkened.
- `-Dcom.eteks.sweethome3d.j3d.renderer=opengl` (or `java3d`) forces a renderer
  and has the priority on the menu choice. `-Dcom.eteks.sweethome3d.opengl.antialiasing`,
  `.shadows` and `.ambientOcclusion` (`true` or `false`) do the same for the options.
- **Help > 3D rendering information** names the graphics card followed by
  `(OpenGL renderer)` when this renderer is the one in use.

| Antialiasing only | With shadows and ambient occlusion |
| --- | --- |
| ![Without shadow](images/render-plain.jpg) | ![With shadows and ambient occlusion](images/render-shadows.jpg) |

If the JOGL classes can't be loaded or the OpenGL canvas can't be created, Java 3D is used and
a message is printed on the error output.

## What it does

Java 3D remains the description of the scene. `HomeComponent3D` builds the same
tree of nodes it builds for Java 3D (walls, rooms, furniture, ground, sky,
lights) and updates it with the same listeners, but the tree is not attached to
a Java 3D universe. `OpenGLSceneRenderer` reads it:

- Each geometry is copied once to a vertex buffer kept by the graphics card and
  shared by every shape that uses it, so the 30 copies of a chair use the
  memory of one. Java 3D sent the vertices of every shape again at each frame.
- An object of the home (a wall, a piece of furniture) is described again only
  when it changes. Models and textures loaded in the background mark their
  object, or all objects, to be described again.
- Shapes are sorted by appearance to change the OpenGL state rarely, shapes out
  of the view frustum are skipped, and transparent shapes are drawn last from
  the farthest to the closest.
- Lights are computed at each pixel by a GLSL 1.20 program: the ambient and
  directional lights of the scene, limited to the groups they are scoped to,
  and the light sources of the lamps of the home (up to 8 per shape, each one
  within the bounds of its room, as in Java 3D). A lamp lights a wall smoothly
  whatever the size of its sub parts. Where shaders or frame buffer objects
  are missing, OpenGL computes the directional lights at each vertex, and
  lamps, shadows, ambient occlusion and antialiasing aren't available.
- Textures use anisotropic filtering when the graphics card offers it.

### Threads

- The **event dispatch thread** is the only one which modifies the nodes. After
  a change, it describes the scene in an immutable `Frame` (`prepareFrame`):
  the lists of shapes, the lights and the camera.
- A **rendering thread** per view (`OpenGL 3D view rendering`) draws the last
  described frame (`renderFrame`). A frame long to draw doesn't block the user
  interface. Frames are drawn on demand, not continuously.
- **Worker threads**, one per processor but one (`OpenGL scene preparation`),
  turn the geometries into vertex buffers and the textures into pixels. The
  rendering thread only copies what is ready to the graphics card, the shapes
  in sight first, then the other ones.

Under Linux, drawing a frame takes the lock of AWT (X11), so the event
dispatch thread waits whenever it draws at the same time. The rendering thread
therefore limits the time it spends copying geometries in a frame (40 ms, or
the time the frame takes to draw if longer,
`-Dcom.eteks.sweethome3d.opengl.uploadTimeBudget` in milliseconds) and pauses
between the frames it draws on its own while a home loads. Windows doesn't
share this lock, and neither limit applies there.

Under Windows, AWT must not erase the background of the canvas: its drawing
hides the frames drawn by OpenGL in an other thread, and the view stays empty.
`SweetHome3D` sets `sun.awt.noerasebackground` to `true` at launch, before AWT
starts. A program which shows `HomeComponent3D` with this renderer under
Windows without `SweetHome3D` has to set this property too.

### Camera

The point of view moves to the camera of the home in 150 ms, as the
interpolator of the Java 3D view does.

### Shadows and ambient occlusion

- Shadows come from a shadow map of 4096 pixels (8192 for the images created
  without a view) fitted to the objects of the home, flat shapes on the ground
  left out. It is drawn again only when an object changes, at most every four
  times the time it takes, and not when the camera moves. With shadows, a main
  light is added from the side of the first directional light, 58 degrees
  above the horizon, and the lights of the scene are dimmed to fill the
  shadows (to 45 %); without them the lights are exactly the ones of Java 3D.
  The light which comes from below, the one that lights ceilings, keeps 90 %
  of its strength: dimmed like the others it showed every ceiling dark gray,
  whatever its color.
- Ambient occlusion is computed from the depth of the frame (scalable ambient
  obscurance, radius 45 cm, 16 samples, depth-aware blur).

### Images: photos, videos, printing

`HomeComponent3D.getOffScreenImage` uses this renderer when it is the chosen
one, with 8 samples per pixel:

- For the displayed view (printing, PDF), the image is drawn by the OpenGL
  context of the view, with the options of the view.
- For the views which aren't displayed (**Create photo** and **Create video**
  at the two fastest quality levels), the image is drawn in an OpenGL context
  without window. The second quality level, which draws the shadow of the
  furniture on the floor with Java 3D, turns on shadows and ambient occlusion.
  This context is kept two minutes after its last image: the models of the
  furniture are still in the graphics card for the next photo.
- `-Dcom.eteks.sweethome3d.opengl.images=false` creates these images with
  Java 3D. Java 3D is also used when the image can't be created.
- A [located screenshot](VIEW_3D_NAVIGATION.md#located-screenshots) of the
  displayed view is drawn by the context of the view too, with what is drawn
  at its center and under the pointer: `HomeComponent3D.prepareOpenGLViewImage`
  describes the scene in the event dispatch thread, as for a frame, and
  `createOpenGLViewImage` draws it from an other thread.

The first image drawn in the context without window pays for a second copy of
the scene: its geometries and its textures aren't shared with the context of
the view. Measured under WSLg (D3D12 layer, GeForce GTX 1660 Ti) on a scratch
home of 395 pieces of the default catalog, at 1920 x 667 with 8 samples, the
models being loaded already (4 runs, while other programs used the computer):

| Image | Time |
| --- | --- |
| First image without shadows from a copy of the home, in a new context | 2.2 to 3.4 s (median 3.0 s); in a run sampled every 20 ms, 1.1 s of 2.3 s copied the geometries in sight (`glBufferData`) |
| Next images from a copy of the home | 0.7 to 2.0 s (median 1.1 s) |
| First image with shadows, after images without shadows of a view which doesn't show the furniture (79 pieces) | 1.3 s against 0.1 s for the next ones: the geometries out of sight are copied too, as they may cast a shadow |
| Image drawn by the displayed view, the first one included | 0.85 to 1.6 s (median 1.1 s) in the thread that asks for it, after 1 ms or less in the event dispatch thread to describe the scene |

So the first image with shadows of a view isn't slow because of the shadow
map: it copies to the graphics card every shape of the home that wasn't in
sight in the previous images. An image drawn by the displayed view never pays
for that copy; it isn't faster than the next images of the other context.
These numbers weren't measured on a large home nor with the native driver of
Windows, where the 54 s of a first image with shadows were reported.

The two best quality levels of photos and videos are ray traced as before.

## Measured

Reference home (435 pieces, about 25,000 shapes, 25.8 million vertices), camera
sweep of `Home3DFpsBenchmark` (20 s after a 45 s warm-up), native Windows,
GeForce GTX 1660 Ti, Java 8, 4 GB heap:

| Renderer | Average FPS | Minimum FPS |
| --- | --- | --- |
| Java 3D (three runs) | 30, 30, 29 | 3, 3, 3 |
| OpenGL, antialiasing (one run) | 58 | 51 |
| OpenGL, antialiasing, shadows and ambient occlusion (four runs) | 58, 58, 58, 58 | 48, 49, 51, 50 |

The sweep moves the camera about 60 times per second, so 58 FPS is the ceiling
of this benchmark and not of the renderer. In the application, the same home
viewed by its visitor draws 11.8 million vertices in 6 ms without antialiasing
and in 7 to 10 ms with every option.

Image of the displayed view at its size: 52 ms against 1,623 ms through
Java 3D (native Windows), 173 to 542 ms against 2,078 to 2,715 ms (WSLg).

Photo of 1200 x 800 pixels created without a view, under WSLg, where copying
geometries to the graphics card is slow:

| | First photo | Next photos |
| --- | --- | --- |
| Java 3D, fastest quality | 2.5 s | 2.5 s |
| OpenGL, fastest quality | 6.5 s | 1.1 s |
| Java 3D, shadows on the floor | 7.6 s | 7.6 s |
| OpenGL, shadows and ambient occlusion | 11.2 s | 4.6 s |

The first OpenGL photo is slower than Java 3D there: it copies the models to
the graphics card, all of them when they cast shadows. Under native Windows a
first photo took 1.8 s and the next one, with shadows, 1.0 s; Java 3D wasn't
timed there.

Event dispatches longer than 50 ms while the reference home opens, under WSLg
(X11), 70 s after launch: 12.0 s in total and 2.6 s for the longest with
OpenGL, 15.3 s and 2.7 s with Java 3D. All the shapes were displayed 29 s
after launch. Almost all of this time is waiting for the lock of AWT.

```bash
make build
# then, as described in AGENTS.md for the native benchmark, add
#   -Dcom.eteks.sweethome3d.j3d.renderer=opengl -Dcom.eteks.sweethome3d.opengl.vsync=false
```

## What differs from Java 3D

- Highlights are computed at each pixel from the location of the viewer, so
  shiny surfaces look smoother and a little brighter than in Java 3D, which
  computes them at each vertex.
- Transparent shapes are sorted by the center of each shape.
- With **Shadows**, the lights differ on purpose (see above).
- An image of the displayed view (printing) is made of what the view displays:
  the marks of a selection shown in the 3D view are in the image, and
  furniture still loading isn't.
- Two parts of a model which overlap exactly flicker differently: which one
  shows depends on the size of the view, as it depends on the order of
  drawing in Java 3D.
- The frame rate overlay is drawn in the top right corner, to leave the top
  left one to the navigation arrows.
- The component of the view isn't a `javax.media.j3d.Canvas3D`: a plug-in
  written for the Java 3D canvas (Pan3dView casts the component of the view
  to `Canvas3D`) can't work with this view. No `Canvas3D` is given to such a
  plug-in, as it would show nothing of what the view displays. When a mouse
  listener of a plug-in throws an exception, in this view or in the Java 3D
  one, it's logged once in one line, like
  `Plug-in Pan3dView fails with the OpenGL 3D view: its mouse listener it.ld.sh3dplugins.pan3dview.Pan3dView$MouseMotionListener3D is disabled (java.lang.ClassCastException: ...)`,
  and this class of listener isn't called anymore until the program starts
  again: before, each press and each move of the mouse wrote a stack trace.
  The listeners of this program and of Java are never disabled: only the
  classes loaded by the class loader of a plug-in are (`tools/PluginFailures`,
  `swing/PluginListenerGuard`). The plug-ins that failed are listed by
  `list_homes` and `app_status` of the [MCP server](MCP_SERVER.md).

## Not tested

- macOS, Linux outside WSLg (X11 with native drivers, Wayland).
- Graphics cards other than the GeForce GTX 1660 Ti (natively and through the
  D3D12 layer of WSLg): the shaders are GLSL 1.20 and should run on any
  OpenGL 2.1 driver, but only these two were run.
- Moving furniture with the mouse in the 3D view by hand. Picking, dragging the
  camera with synthetic mouse events, moving, hiding, deleting and adding
  furniture, switching renderers and a screen scaled at 200% were checked by
  scripts in the running application.
- The light sources of lamps against the displayed Java 3D view: the image
  compared was a Java 3D off-screen image, which doesn't limit the default
  lights to the outside of the rooms as the displayed views do.

## Tests

- `PluginListenerGuardTest` (no OpenGL context needed): a listener loaded as
  the ones of a plug-in is called once, logged in one line and listed, while
  the same listener loaded as a class of the program keeps throwing.
  `PluginListener3DViewTest` and `LocatedScreenshot3DViewTest` do the same
  with the displayed OpenGL view, and take a located screenshot with it; they
  need OpenGL and aren't run by `make test-gui`.
- `OpenGLMeshTest` (no OpenGL context needed): quads, strips, fans, indexed
  geometries and lines turned into lists of triangles and segments.
- `OpenGLSceneRendererTest`: a lit square drawn off screen, its pixels and its
  picking; frames whose geometries are prepared by the worker threads and an
  image at an other size; a light source computed at each pixel; the shadow of
  a square on the ground. It needs an OpenGL context, so it is in
  `GL_TEST_EXCLUDES` and runs with `make test-local` or
  `make test TEST_SOURCES=test/com/eteks/sweethome3d/j3d/OpenGLSceneRendererTest.java`.
