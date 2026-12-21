package com.rpkmanov.framed.data

object LearnContent {

    val lessons: List<CompositionLesson> = listOf(
        CompositionLesson(
            id = "thirds",
            title = "Rule of Thirds",
            kicker = "Foundation",
            summary = "Give your subject room to breathe, then place it where the eye naturally lands.",
            body = "Divide the frame into nine equal parts. The four intersections are resting points for the eye. Put your subject on one of them rather than dead center, and keep the horizon on a horizontal third. The result feels intentional without feeling stiff.",
            drill = "Photograph a person or a lamp post three ways: centered, on the left third, and on the right third. Compare which version tells you the most about where they are looking or moving.",
            checks = listOf(
                "Is the subject's eye or strongest edge near an intersection?",
                "Is the horizon on the upper or lower third?",
                "Does the empty space point toward something?",
            ),
            diagram = LessonDiagram.THIRDS,
        ),
        CompositionLesson(
            id = "lines",
            title = "Leading Lines",
            kicker = "Direction",
            summary = "Use roads, rails, shadows and walls to pull the viewer straight into the picture.",
            body = "Lines are the arrows of a photograph. Find a line in the scene and place yourself where it runs toward your subject. Diagonals feel energetic; a low camera position makes ordinary pavement or railings dramatic. Let the line enter from a corner rather than cutting the frame in half.",
            drill = "Find a curb, bench, railing or row of windows. Shoot it once standing and once crouched low. Keep the line aimed at a clear destination.",
            checks = listOf(
                "Does a line lead toward the subject or away from it?",
                "Is there a clean starting point near a frame corner?",
                "Have you removed competing lines in the background?",
            ),
            diagram = LessonDiagram.LINES,
        ),
        CompositionLesson(
            id = "frame",
            title = "Frame Within a Frame",
            kicker = "Focus",
            summary = "Shoot through doorways, branches or windows to wrap the story in a second frame.",
            body = "A foreground shape around the edges of your picture acts like a spotlight. It adds depth and tells the viewer where to look first. Keep the inner opening large enough that your subject is never cramped, and expose for the subject rather than the dark surround.",
            drill = "Use a doorway, window, arch or gap between leaves. Step back until the opening makes a clean border around your subject.",
            checks = listOf(
                "Does the foreground frame touch at least two edges?",
                "Is the subject clearly separated from the inner border?",
                "Are edges intentional rather than accidental clutter?",
            ),
            diagram = LessonDiagram.FRAME,
        ),
        CompositionLesson(
            id = "space",
            title = "Negative Space",
            kicker = "Breathing room",
            summary = "What you leave out is as powerful as what you put in.",
            body = "A quiet area of sky, wall or water makes a small subject feel bold. Negative space also creates mood: space in front of a moving person feels open and optimistic; space behind them feels tense. Simplify until only the essential shapes remain.",
            drill = "Shoot a single subject against a blank sky or plain wall. Fill less than a third of the frame with the subject and adjust until the background has no distractions.",
            checks = listOf(
                "Are there stray objects in the empty space?",
                "Does the subject sit on a third or a deliberate center?",
                "Does the space suggest movement or stillness?",
            ),
            diagram = LessonDiagram.SPACE,
        ),
        CompositionLesson(
            id = "symmetry",
            title = "Symmetry & Balance",
            kicker = "Order",
            summary = "Align the center and let matching shapes create calm, graphic impact.",
            body = "Symmetry works when it is precise. Find a reflection, a corridor or an architectural façade, then line up the middle of the camera with the axis of the scene. Small mistakes read as accidents, so also look for one asymmetric detail to break the pattern.",
            drill = "Photograph a doorway, bridge or reflection straight on. Level the camera, then wait for a person or bright color to enter one side.",
            checks = listOf(
                "Is the center axis truly centered and level?",
                "Do both sides have similar visual weight?",
                "Is there one detail that keeps it from feeling static?",
            ),
            diagram = LessonDiagram.SYMMETRY,
        ),
        CompositionLesson(
            id = "golden",
            title = "Spiral Flow",
            kicker = "Natural rhythm",
            summary = "Let shapes curl inward toward the decisive detail.",
            body = "The golden spiral is less a strict rule than a way of seeing flow. Look for winding paths, layered hills, stairs or the curl of a face and shoulder. Place the tightest, most detailed part where the spiral would end, then let larger shapes guide the eye there.",
            drill = "Look for a spiral, curve or layered path. Shoot wide first, then move closer to emphasize the curl toward your focal point.",
            checks = listOf(
                "Does the eye travel in a curve rather than straight out?",
                "Is the focal detail at the end of the flow?",
                "Are large shapes supporting the detail?",
            ),
            diagram = LessonDiagram.GOLDEN,
        ),
        CompositionLesson(
            id = "depth",
            title = "Layers & Depth",
            kicker = "Story",
            summary = "Build foreground, subject and background so the picture has somewhere to go.",
            body = "A photograph feels tangible when it has layers. Start with an interesting foreground close to the lens, place your subject in the middle distance, and keep a recognizable background behind them. Changing your height changes how those layers overlap.",
            drill = "Compose a portrait or scene with three distances: something close, your subject, and a distant backdrop. Take one frame at eye level and one from knee height.",
            checks = listOf(
                "Is there a clear foreground element?",
                "Does the subject separate cleanly from the background?",
                "Do the layers overlap with intention?",
            ),
            diagram = LessonDiagram.DEPTH,
        ),
        CompositionLesson(
            id = "light",
            title = "Chasing Light",
            kicker = "Exposure",
            summary = "Read the light before you read the scene.",
            body = "Hard light creates crisp shadows and shape; soft light flatters skin and reveals texture. Notice where the brightest area is and decide whether it should dominate or be balanced. Slightly underexposing highlights often preserves more mood than lifting the shadows.",
            drill = "Photograph the same subject in backlight and open shade. Watch what happens to the edges of the subject and choose the version that matches the mood you want.",
            checks = listOf(
                "Is the brightest area leading to the subject or away?",
                "Are the highlights and shadows doing a job?",
                "Is the exposure protecting the mood you want?",
            ),
            diagram = LessonDiagram.LIGHT,
        ),
    )

    val poses: List<Pose> = listOf(
        // Portrait
        Pose("p_soft_look", "Soft Over-Shoulder", PoseCategory.PORTRAIT, PoseShape.HAND_IN_HAIR, cue = "Turn shoulders three-quarters away and look back toward the lens.", tip = "Keep the chin slightly forward to define the jawline."),
        Pose("p_hands_hair", "Hands in Hair", PoseCategory.PORTRAIT, PoseShape.HAND_IN_HAIR, mirrored = true, cue = "Lift one hand into your hair and drop the opposite elbow.", tip = "Use relaxed fingers; avoid gripping the hair tightly."),
        Pose("p_window_light", "Window Portrait", PoseCategory.PORTRAIT, PoseShape.WINDOW, cue = "Face the light at a 45-degree angle near a window edge.", tip = "Expose for the lit cheek and let the far side fall into soft shadow."),
        Pose("p_crossed_arms", "Quiet Confidence", PoseCategory.PORTRAIT, PoseShape.ARMS_CROSSED, cue = "Cross your arms loosely and shift weight onto one leg.", tip = "Leave a little space between hands and arms so the pose does not look closed."),
        Pose("p_coffee_portrait", "Coffee Break", PoseCategory.PORTRAIT, PoseShape.COFFEE, cue = "Hold a cup near chest height and glance just past the camera.", tip = "Tilt the cup slightly so the rim and hand read clearly in silhouette."),
        Pose("p_book_portrait", "Between Pages", PoseCategory.PORTRAIT, PoseShape.BOOK, cue = "Hold an open book low and look up from it toward the lens.", tip = "Angle the book cover toward the camera so it adds a pop of color."),

        // Standing
        Pose("p_relaxed", "Easy Stand", PoseCategory.STANDING, PoseShape.RELAXED, cue = "Stand with feet apart, one knee soft, and arms hanging naturally.", tip = "Turn the torso slightly away from square-on to create shape."),
        Pose("p_hand_hip", "Hand on Hip", PoseCategory.STANDING, PoseShape.HAND_ON_HIP, cue = "Plant one hand on your hip and pop the opposite hip out.", tip = "Make a triangle with the bent elbow to add structure."),
        Pose("p_walk", "Mid-Stride", PoseCategory.STANDING, PoseShape.WALK, cue = "Walk slowly across the frame and let the arms swing naturally.", tip = "Ask for several steps; the third or fourth is usually the most relaxed."),
        Pose("p_lookback", "Look Back", PoseCategory.STANDING, PoseShape.LOOK_BACK, cue = "Walk away, then turn your head and shoulders back toward the camera.", tip = "Pause the turn for a beat so the movement stays crisp."),
        Pose("p_pockets", "Pockets & Long Lines", PoseCategory.STANDING, PoseShape.POCKETS, cue = "Slide both hands into pockets and lean slightly back.", tip = "Shoot from a little lower to lengthen the legs."),
        Pose("p_peace", "Playful Peace", PoseCategory.STANDING, PoseShape.PEACE, cue = "Hold a relaxed peace sign near your cheek and tip your head.", tip = "Keep the elbow close to your ribs rather than raised high."),
        Pose("p_twirl", "Coat Twirl", PoseCategory.STANDING, PoseShape.TWIRL, cue = "Turn quickly so a coat, skirt or scarf swings outward.", tip = "Use continuous capture and pick the frame with the cleanest shape."),
        Pose("p_jump", "Jump Frame", PoseCategory.STANDING, PoseShape.JUMP, cue = "Jump at the top of the frame with knees tucked or arms open.", tip = "Shoot from low down and leave sky above for height."),

        // Sitting
        Pose("p_chair", "Chair Lean", PoseCategory.SITTING, PoseShape.SIT_CHAIR, cue = "Sit toward the front of a chair and lean one elbow on the knee.", tip = "Point the knees slightly to the side to create a diagonal."),
        Pose("p_steps", "Steps Casual", PoseCategory.SITTING, PoseShape.SIT_STEPS, cue = "Sit on a step with elbows on knees and look off-camera.", tip = "Align the step edge with the lower third."),
        Pose("p_squat", "Low Squat", PoseCategory.SITTING, PoseShape.SQUAT, cue = "Crouch low with one forearm resting across a knee.", tip = "Keep the back long and lift the chin slightly."),
        Pose("p_railing", "Railing Rest", PoseCategory.SITTING, PoseShape.RAILING, cue = "Lean both forearms on a railing and look into the distance.", tip = "Put the railing on a lower third and leave space ahead of the gaze."),
        Pose("p_bike", "Bike Stop", PoseCategory.SITTING, PoseShape.BIKE, cue = "Sit on a stopped bicycle with one foot on the ground.", tip = "Turn the front wheel toward the camera for a strong shape."),
        Pose("p_picnic", "Floor Lounge", PoseCategory.SITTING, PoseShape.SIT_STEPS, mirrored = true, cue = "Sit on the ground with one knee up and one hand resting behind you.", tip = "Shoot from slightly above and keep the supporting arm relaxed."),

        // Street
        Pose("p_lean_wall", "Against the Wall", PoseCategory.STREET, PoseShape.LEAN_WALL, cue = "Lean a shoulder against a wall and cross one ankle over the other.", tip = "Leave a strip of wall beside the subject for context."),
        Pose("p_camera_hold", "Photographer's Pause", PoseCategory.STREET, PoseShape.CAMERA_HOLD, cue = "Hold a camera at chest height and look down at the screen.", tip = "Catch the light on the camera lens with a slight angle."),
        Pose("p_street_walk", "Crossing the Street", PoseCategory.STREET, PoseShape.WALK, mirrored = true, cue = "Cross at a crossing and glance toward the light.", tip = "Frame the subject on a third with the street lines leading to them."),
        Pose("p_wall_frame", "Doorway Pause", PoseCategory.STREET, PoseShape.WINDOW, cue = "Stand in a doorway with one shoulder touching the frame.", tip = "Use the doorway as a natural frame inside your composition."),
        Pose("p_far_away", "Distant Figure", PoseCategory.STREET, PoseShape.RELAXED, cue = "Stand small in a large open space and look toward the horizon.", tip = "Give more space in the direction the subject faces."),

        // Selfie
        Pose("p_selfie_phone", "Classic Selfie", PoseCategory.SELFIE, PoseShape.PHONE_SELFIE, cue = "Hold the phone slightly above eye level and tilt your head.", tip = "Keep the phone just off-center so it does not cover your face."),
        Pose("p_selfie_side", "Side Glance Selfie", PoseCategory.SELFIE, PoseShape.SELFIE_SIDE, cue = "Turn three-quarters to the side and glance back at the camera.", tip = "Extend the phone arm slightly forward to open up the shoulders."),
        Pose("p_selfie_peace", "Selfie Peace", PoseCategory.SELFIE, PoseShape.PEACE, cue = "Make a peace sign near the corner of the frame at eye level.", tip = "Keep the hand slightly in front of the shoulder, not covering the face."),
        Pose("p_selfie_coffee", "Morning Selfie", PoseCategory.SELFIE, PoseShape.COFFEE, cue = "Hold a cup near the lower corner and tilt your chin slightly down.", tip = "Catch window light from the side for soft shadows."),
        Pose("p_selfie_walk", "Walking Selfie", PoseCategory.SELFIE, PoseShape.WALK, cue = "Hold the phone ahead and walk steadily toward the light.", tip = "Keep the arm partly bent for a steadier frame."),
    )

    val poseCategories: List<PoseCategory> = PoseCategory.entries

    fun lesson(id: String?): CompositionLesson? = lessons.firstOrNull { it.id == id }
    fun pose(id: String?): Pose? = poses.firstOrNull { it.id == id }
}
