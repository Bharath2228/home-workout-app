# HomeForge

An Android workout planner and tracker built around the plates you actually own. Everything is stored on
the phone, so it works offline.

## Features

### Today
- One screen with this week's training days, the next workout and a start button.
- Set a goal weight and log weigh-ins. The app averages them, shows your weekly rate and roughly how long is left,
  and tells you if you are losing too fast. A goal below the healthy range for your height isn't accepted.
- Short on time: pick 30, 20 or 15 minutes and the workout keeps its main exercises with fewer sets and shorter rests.
- Circuit mode: one set of each exercise, round after round, with 15 seconds between exercises and a minute between rounds.
- A home screen widget with the next workout, your weekly streak and a Start button (Settings > Add widget).

### Your equipment
- Enter your plates (weight and count, as the total you own). Add, remove or change them any time.
- Every suggested weight is one you can really build. Three set-ups are handled: a single dumbbell, a pair of
  dumbbells (both loaded the same) and a barbell. Both ends of a rod always get the same plates.
- A **visual Plate Calculator** shows an interactive barbell graphic with colour-coded stacked plates for any
  target weight. Tap the plate pill on any exercise card (in Routines or during a live workout) to open it and
  step the weight up or down to find the nearest buildable load.
- Warm-up sets for the first heavy lift of a workout, built from loads you can make. Tap **+ Add** next to the
  warm-up suggestion to inject those sets directly into the live log.
- A general mobility warm-up checklist shown before every training day, and logged with the workout.

### Plans, calendar and levels
- Two plans, chosen by how many days a week you can train: Full body (2 to 3 days) and a 6-day body-part
  split (Chest, Back, Legs, Shoulders, Arms, Core), for experienced lifters training 5 to 6 days a week.
  Each has a plain-words description.
- Readable day names (Day 1, Chest, Legs) and a line saying which muscles the day trains.
- An optional Core day for a rest day. Every other training day already ends with core work.
- A calendar with a start date and your training weekdays. A missed workout stays next and later dates slide back,
  so no part of the plan is skipped. Workouts on rest days count as extras. Weeks, done and missed counts are shown.
- Three levels: Beginner, Intermediate, Advanced. Level changes the exercises, the number of sets and where new
  exercises start. You move up automatically after 24 completed workouts (Intermediate) and 72 (Advanced), or you
  can pick your level yourself.
- With plates to use, the main lifts are loaded exercises that can keep getting heavier; bodyweight versions are a swap away.
- Pull-ups and hangs only appear in plans if you say in Settings that you have a pull-up bar.
- A no-equipment mode that builds workouts from bodyweight exercises only.
- Training goals (strength, muscle gain, weight loss) that set rep ranges and rest times. Weight loss keeps the main
  lifts heavy, shortens rests and ends each workout with a cardio finisher (low impact for beginners) that changes from day to day.
- Exercise variations rotate every 4 weeks. You can also swap any exercise yourself.
- Build your own workouts with the exercises, sets and reps you want, and start them from Plan or Today. They count
  toward your streak and level but don't move the plan forward.

### Exercises
- 119 exercises across squat, hinge, lunge, push, horizontal pull, vertical (lat) pull, biceps, triceps,
  shoulders, core, calves and cardio, each a genuine beginner-to-advanced progression rather than an arbitrary list.
- Step-by-step instructions, form cues and common mistakes for every exercise and warm-up move.
- Each exercise page lists the muscles it works most, the ones that help, and the calories 10 minutes of it burn.
- One-sided exercises say "each side", and a side plank runs its timer once per side.
- An animated drawing for every exercise and warm-up move, made in code, with the working muscles in green. 22 exercises also have photos,
  with credits (see below), and a button opens a video search for any exercise.

### Logging a workout
- Log weight and reps for each set, with last time's result shown.
- Add, remove and reorder exercises and sets during a workout.
- Can't do an exercise today? **Swap exercise** offers similar ones for the same muscles. Sets you already did are kept,
  and your plan doesn't change.
- **Add Exercise picker** with a live search bar and muscle-group filter chips (Push, Pull, Legs, Arms,
  Shoulders, Core, Cardio) so you can find exercises instantly by name or category.
- Rate how a set felt (easy, OK, hard) once you tick it done. Weight and rep suggestions use that alongside your
  reps: a hard set holds the weight even if you hit every rep, and an easy set can jump further.
- Link an exercise to the next one as a superset: no rest timer between them, only after the pair.
- A rest timer starts when you tick a set, with vibration and a beep when it ends. You only get a
  notification if you are in another app when the rest ends, and it goes away by itself after a minute.
- Voice cues speak countdowns, halfway and ten-second calls and the next exercise, using the phone's own speech engine.
  Turn them off in Settings.
- Weight, sets and reps adapt to how your last sessions went, and each change shows a short reason: weight up,
  hold, one step lighter, a deload after three stalled sessions, or an extra set once you reach your heaviest load.
- Timed exercises such as planks have their own countdown, with a few seconds to get into position.
- The workout clock, finished sets and rest countdown stay visible on every tab while a workout is running.
- The screen stays on during a workout and dims after 10 seconds without a touch to save battery. Touching it, or a
  rest ending, brightens it. While paused, or after 10 minutes with nothing happening, the phone can switch the screen
  off as usual. Change the delay or turn it off in Settings.
- Pause a workout (phone call, interruption) and resume later; the paused time isn't counted in the length.
- The in-progress workout is saved as you go, so it survives the app being closed or killed, not just backgrounded.
- Edit or delete past workouts and sets.
- A running timer shows how long the workout has taken. The length is saved with each workout and shown in your
  history, and the start and end times go to Health Connect.
- A **Workout Complete** celebration dialog appears when you finish, showing total duration, volume lifted
  (total kg moved), sets completed, and any personal records broken during the session.

### Progress
- Charts of your top weight (or total reps) per exercise, and your best set.
- **Estimated one-rep max (Est. 1RM)** shown alongside your all-time best using the Epley formula
  (`weight × (1 + reps / 30)`), so you can compare strength across different rep ranges.
- Personal-record messages when you finish a workout, and a weekly streak.
- Body weight and measurements (waist, chest, upper arm, thigh) over time.
- A weekly check-in: workouts done against planned, weight lifted, average body weight and new records compared with the
  week before, plus one suggestion. A Sunday evening reminder for it is off until you turn it on in Settings.
- Progress photos, two side by side. They stay in the app's private storage: not in the gallery, the backup file or
  the phone's cloud backup, and their location data is removed.
- Warnings for six training days in a row, a sharp jump in weekly sets and long breaks.
- Estimated calories burned: planned on Today, live during a workout, for each past workout, and per week on Progress.

### Health Connect (optional)
- Sends each workout to Health Connect as a strength-training session, with the exercises and reps.
- Adds an estimated calorie burn (from your body weight, workout length and the exercises you did, using your weight at the time and the
  [2024 Adult Compendium of Physical Activities](https://pacompendium.com/conditioning-exercise/)) and your body weight.
- Deleting or editing a workout updates Health Connect. Needs a real phone with Health Connect.

### Everything else
- Reminders on your training days, skipped if you already trained or are training.
- Backup: export your data to a file and import it again.
- A welcome screen that sets your level, plan and goal. Light and dark themes, following the phone or set in the app.

## Picture credits

The exercise pictures in `app/src/main/res/drawable-nodpi/` come from the [wger](https://wger.de) exercise
database and are used under Creative Commons Attribution-ShareAlike licenses (CC BY-SA 3.0 and 4.0). They were
cropped and resized. Authors and source pages for each picture are listed in the app under
Settings > Picture credits, and in `app/src/main/java/com/bharath/homeforge/domain/ExerciseMedia.kt`.

## Limits

- Calories are a rough estimate, not a measurement. Heart rate comes only from a wearable.
- Reminders can arrive a few minutes late.
- Voice cues are in English and need a speech engine on the phone; most have one.
- Uninstalling the app deletes your progress photos. They have no other copy.
- Data lives on the phone. Use Settings > Backup to keep a copy.

## Tech

Kotlin, Jetpack Compose and Material 3, Room for storage, Health Connect client, minimum Android 8.0 (API 26).
Open the project in Android Studio to build and run it. The unit tests cover the weight, plan, schedule, level,
adaptation and backup logic and run with the Gradle `test` task.
