# Launcher icon sources (base64)

The IG-gradient launcher icon PNGs live here as base64 text files
(`<res-relative-path>.png.b64`), mirroring their destination under
`app/src/main/res/`.

Why: the GitHub snapshot push used for this project only accepts UTF-8
text files, so binary PNGs cannot be committed directly. The
`decodeLauncherIcons` Gradle task in `app/build.gradle.kts` decodes
these files back into `src/main/res/` before resources are processed,
so a clean GitHub checkout builds the gradient icon. Files are only
rewritten when their content differs.

To update an icon: replace the PNG in `src/main/res/`, then regenerate
its `.b64` here with `base64 -w 76 <png> > icon-src/<path>.png.b64`.
