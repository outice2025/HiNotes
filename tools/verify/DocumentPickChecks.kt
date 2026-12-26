package com.hiapps.hinotes.ui.screens

import java.io.File
import kotlin.system.exitProcess

/**
 * Standalone checks for the three things this round went wrong on, run by tools/verify/run.ps1.
 *
 * Each of them failed on a real phone while passing every build-time check there is, which is why
 * they are executed here instead of reasoned about:
 *
 * - the document pick, whose request code one Android 16 device refused outright;
 * - the back transition, whose dismissed page has to travel far enough and stay opaque, or it
 *   leaves an afterimage;
 * - the opening frame, which was drawn before the stored settings had been read and so flashed the
 *   wrong theme.
 *
 * The activity and screen halves are read from source rather than reflected on: `android.jar`'s
 * stubs throw from every method body, so what is being checked is that the code still says what it
 * must, and that no earlier mistake has crept back.
 */
object DocumentPickChecks {

    private var failures = 0

    private fun check(name: String, condition: Boolean, detail: String = "") {
        if (condition) {
            println("  ok    $name")
        } else {
            failures++
            println("  FAIL  $name ${if (detail.isEmpty()) "" else "-> $detail"}")
        }
    }

    /** A source file with its comment lines dropped, so prose about a mistake is not the mistake. */
    private fun code(path: String): String {
        val file = File(path)
        check("$path is readable", file.isFile)
        if (!file.isFile) return ""
        val kept = ArrayList<String>()
        for (line in file.readLines()) {
            val trimmed = line.trimStart()
            if (trimmed.startsWith("*") || trimmed.startsWith("//") || trimmed.startsWith("/*")) {
                continue
            }
            kept.add(line)
        }
        return kept.joinToString("\n")
    }

    @JvmStatic
    fun main(args: Array<String>) {
        picks()
        transitions()
        startup()
        readme()

        if (failures == 0) {
            println("document pick checks: all checks passed")
        } else {
            println("document pick checks: $failures failed")
            exitProcess(1)
        }
    }

    /**
     * The import's file picker.
     *
     * What the platform enforces: `Activity.startActivityForResult` rejects any request code wider
     * than the low 16 bits, which is exactly what it did to the code the activity-result registry
     * handed out. The number this app chooses itself has to fit, and both halves of the handover -
     * the constant the picker is started with, the constant the activity compares against - have to
     * be the same one.
     */
    private fun picks() {
        println("document pick request code")

        check(
            "request code fits in lower 16 bits",
            REQUEST_OPEN_DOCUMENT in 0..0xFFFF,
            "0x${REQUEST_OPEN_DOCUMENT.toString(16)}",
        )
        check("request code is positive", REQUEST_OPEN_DOCUMENT > 0, "$REQUEST_OPEN_DOCUMENT")

        val activity = code("app/src/main/java/com/hiapps/hinotes/MainActivity.kt")
        val screen = code("app/src/main/java/com/hiapps/hinotes/ui/screens/BackupScreen.kt")

        check(
            "the activity routes the code the picker was started with",
            activity.contains("REQUEST_OPEN_DOCUMENT ->") &&
                activity.contains("PickedDocumentRelay.publish("),
        )
        check(
            "the picture picker's result reaches its own relay",
            activity.contains("pickedImage(data)") && activity.contains("PickedImageRelay.publish("),
            "the editor's picture pick arrives through the same handover",
        )
        check(
            "a picture picker that answers without a picture is reported",
            activity.contains("PickedImageRelay.refuse()"),
            "a tap that silently did nothing is the fault this guards",
        )
        check("the activity accepts only a successful result", activity.contains("Activity.RESULT_OK"))
        check("the activity overrides onActivityResult", activity.contains("override fun onActivityResult("))
        check(
            "the activity hands the URI to the relay the screen reads",
            activity.contains("PickedDocumentRelay.publish("),
        )

        check(
            "the picker no longer goes through the activity-result registry",
            !screen.contains("rememberLauncherForActivityResult"),
            "the registry's request code is the one that was refused",
        )
        check(
            "the picker is started with the shared request code",
            screen.contains("startActivityForResult(openDocumentIntent(), REQUEST_OPEN_DOCUMENT)"),
        )
        check("a returned file is consumed from the relay", screen.contains("PickedDocumentRelay.consume()"))
        check(
            "the confirmation names the file",
            screen.contains("stringResource(R.string.backup_import_confirm_message, chosen.name)"),
        )
        // The question is asked about a file that came back, not about one that was never picked.
        check("no row raises a confirmation on its own", !screen.contains("onClick = { pendingImport ="))
        check("the confirmation is driven by the picked file", screen.contains("val chosen = pickedFile"))
    }

    /**
     * The screen transition.
     *
     * The pages move on the `ui.transition` package: Material 3 Shared Axis (30 dp of travel on one
     * 440 ms emphasized curve) with a Fade Through handoff, in which the leaving page fades out
     * over 154 ms and the arriving page fades in over the following 286 ms. A return is that same
     * pair mirrored. The package owns the timings and the direction signs; the nav host feeds it
     * the signed 30 dp axis distance, takes the forward pair for a push and the mirrored pair for a
     * pop, keeps the opaque surface behind the handoff, and arms its guard on all four transitions.
     *
     * The app-local spec this replaced must stay gone: a second set of durations or a second slide
     * would let the push and the pop drift apart again.
     */
    private fun transitions() {
        println("screen transitions")

        val app = code("app/src/main/java/com/hiapps/hinotes/ui/HiNotesApp.kt")
        val transition = code(
            "app/src/main/java/com/hiapps/hinotes/ui/transition/SharedAxisTransition.kt",
        )

        check(
            "the transition package is the app's own",
            transition.contains("package com.hiapps.hinotes.ui.transition"),
        )
        check(
            "the shared axis travels 30 dp on the 440 ms emphasized curve",
            transition.contains("TransitionMillis: Int = 440") &&
                transition.contains("val Distance: Dp = 30.dp") &&
                transition.contains("CubicBezierEasing(0.2f, 0f, 0f, 1f)"),
        )
        check(
            "the one slide spec uses the emphasized curve on the shared clock",
            transition.contains("tween(TransitionMillis, easing = EmphasizedEasing)"),
        )
        check(
            "the fade hands over at 154 ms and finishes with the slide",
            transition.contains("FadeOutMillis: Int = 154") &&
                transition.contains("FadeInMillis: Int = 286") &&
                transition.contains("tween(FadeOutMillis, easing = LinearEasing)") &&
                transition.contains(
                    "tween(FadeInMillis, delayMillis = FadeOutMillis, easing = LinearEasing)",
                ),
        )
        check(
            "forward enters from the end edge and exits the other way",
            transition.contains("val shift = if (forward) distancePx else -distancePx") &&
                transition.contains("slideInHorizontally(SharedAxisDefaults.Slide) { shift }") &&
                transition.contains("slideOutHorizontally(SharedAxisDefaults.Slide) { -shift }"),
        )
        check(
            "a target at the current depth or deeper counts as forward",
            transition.contains("forward = depth(targetState) >= depth(initialState)"),
        )
        check(
            "the package's container keeps an opaque surface behind the handoff",
            transition.contains("backgroundColor: Color = MaterialTheme.colorScheme.surface") &&
                transition.contains(".background(backgroundColor)"),
        )
        check(
            "the app takes its transition from the package",
            app.contains("import com.hiapps.hinotes.ui.transition.SharedAxisDefaults") &&
                app.contains("import com.hiapps.hinotes.ui.transition.sharedAxisTransition"),
        )

        // The four NavHost lambdas, each read from its header to its closing `},`. A missing header
        // reads as empty, so it fails the checks below instead of borrowing a neighbour's body.
        fun body(name: String): String {
            val header = "$name = {"
            if (!app.contains(header)) return ""
            return app.substringAfter(header).substringBefore("},")
        }

        val enter = body("enterTransition")
        val exit = body("exitTransition")
        val popEnter = body("popEnterTransition")
        val popExit = body("popExitTransition")

        check(
            "a push enters from the end edge and leaves toward the start edge",
            enter.contains(
                "sharedAxisTransition(forward = true, distancePx = axisDistance).targetContentEnter",
            ) && exit.contains(
                "sharedAxisTransition(forward = true, distancePx = axisDistance).initialContentExit",
            ),
            "forward = enter right / exit left",
        )
        check(
            "a pop mirrors that pair",
            popEnter.contains(
                "sharedAxisTransition(forward = false, distancePx = axisDistance).targetContentEnter",
            ) && popExit.contains(
                "sharedAxisTransition(forward = false, distancePx = axisDistance).initialContentExit",
            ),
            "pop = enter left / exit right",
        )
        check(
            "the axis follows the layout direction",
            app.contains("LayoutDirection.Rtl") &&
                app.contains("SharedAxisDefaults.Distance.roundToPx()") &&
                app.contains("if (layoutDirection == LayoutDirection.Rtl) -distance else distance"),
        )
        check(
            "the nav host keeps the theme surface behind the handoff",
            app.contains("background(MaterialTheme.colorScheme.surface)"),
        )
        check(
            "every one of the four transitions arms the guard",
            listOf(enter, exit, popEnter, popExit).all { it.contains("armGuard()") },
        )
        check(
            "the guard runs on the package's transition clock",
            app.contains("delay(SharedAxisDefaults.TransitionMillis.toLong() + SETTLE_MS)"),
        )
        check(
            "the old transition code is gone from the app",
            listOf(
                "TRANSITION_MS",
                "SharedAxisDistance",
                "FADE_THROUGH_THRESHOLD",
                "EmphasizedEasing",
                "SharedAxisSlide",
                "FadeThroughOut",
                "FadeThroughIn",
                "sharedAxisEnter",
                "sharedAxisExit",
            ).none { app.contains(it) } &&
                !app.contains("CubicBezierEasing") &&
                !app.contains("LinearEasing"),
            "a second spec in the app would let the push and the pop drift apart",
        )
        check(
            "no page sweeps the full width",
            !app.contains("PARALLAX_DIVISOR") && !app.contains("initialOffsetX = { it }"),
        )
    }

    /**
     * The opening frame.
     *
     * The theme is derived from the settings flow, which emitted its stored values a moment after
     * the first composition - so that composition was drawn with the defaults, and on a phone whose
     * system is light while the app is set to dark, the app visibly opened light and then flipped.
     * The stored settings are now read before anything is published.
     */
    private fun startup() {
        println("first frame")

        val model = code("app/src/main/java/com/hiapps/hinotes/ui/AppViewModel.kt")
        val store = code("app/src/main/java/com/hiapps/hinotes/data/Preferences.kt")

        check("the settings are read before the state is published", model.contains("initialSettings"))
        check("the read blocks until it has an answer", store.contains("runBlocking { current() }"))
        check(
            "the theme still comes from the settings flow",
            model.contains("val settings: StateFlow<HiNotesSettings>"),
        )
    }

    /**
     * Every link the two READMEs make, and every anchor they point at.
     *
     * GitHub does not render a heading itself with an id. It renders `<h2>` bare and follows it
     * with `<a id="user-content-<slug>">`, which is also the id its own permalink anchors point at
     * - checked against the live page, where `id="user-content-english"` exists and `id="english"`
     * does not. A link written against the bare heading text therefore names an element that is not
     * in the document, which is what a language switch written as an in-page fragment once did.
     *
     * The READMEs are one document per language now - `README.md` is the English one and is what the
     * repository shows, and `README.zh-CN.md` is the Chinese one - so the switch between them is a
     * file link rather than a fragment, and each file has to point at the other by name.
     */
    private fun readme() {
        println("README anchors")

        val english = File("README.md")
        val chinese = File("README.zh-CN.md")
        check("README.md is readable", english.isFile)
        check("README.zh-CN.md is readable", chinese.isFile)
        if (!english.isFile || !chinese.isFile) return

        val englishText = english.readText()
        val chineseText = chinese.readText()

        check(
            "the English page links to the Chinese one",
            englishText.contains("(README.zh-CN.md)"),
            "the repository shows README.md, so that is where the switch has to be",
        )
        check(
            "the Chinese page links back to the English one",
            chineseText.contains("(README.md)"),
        )

        for (text in listOf(englishText, chineseText)) {
            val renderedIds = HashSet<String>()
            for (line in text.lines()) {
                val heading = Regex("^#{1,6}\\s+(.+?)\\s*$").find(line)?.groupValues?.get(1)
                    ?: continue
                val slug = heading.lowercase()
                    .replace(Regex("[^\\p{L}\\p{N}\\s-]"), "")
                    .trim()
                    .replace(Regex("\\s+"), "-")
                renderedIds.add("user-content-$slug")
            }
            // An explicit anchor in the file renders under its own id, so it counts as well.
            for (match in Regex("<a\\s+id=\"([^\"]+)\"").findAll(text)) {
                renderedIds.add(match.groupValues[1])
            }

            val broken = ArrayList<String>()
            for (match in Regex("href=\"#([^\"]+)\"").findAll(text)) {
                val target = match.groupValues[1]
                if (!renderedIds.contains(target)) broken.add("#$target")
            }
            check(
                "every heading link resolves to an id the page renders",
                broken.isEmpty(),
                broken.joinToString(", "),
            )
        }
    }
}
