These .svg files are illustrated PLACEHOLDER graphics (simple shapes in the
site's color theme) — not real photos, since they were generated without
internet access. Swap in real trainer photos any time:

1. Put your photo files in this folder (any format: .jpg, .png, .webp).
2. Update the "image" filename for each trainer in:
   - backend/.../controller/TrainerController.java, and/or
   - frontend/script.js (FALLBACK_TRAINERS)
   to match your new filename exactly.
3. Restart the backend (mvn spring-boot:run) and reload the page.

If a photo file is missing or fails to load, the trainer's initials show
instead automatically — nothing breaks.
