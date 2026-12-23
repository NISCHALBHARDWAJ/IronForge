# Deploying Iron Forge

This gets your project from "runs on my laptop" to a real, shareable URL.
None of this is done for you automatically — it needs your own free accounts
on the services below — but everything in the codebase is already set up
for it.

## 1. Push your code to GitHub

If you haven't already:
```bash
cd gym-website
git init
git add .
git commit -m "Iron Forge gym website"
```
Create a new repo on GitHub, then follow its instructions to push this up.
Employers/teachers will usually want the GitHub link too, not just the live site.

## 2. Deploy the backend (Render)

1. Go to https://render.com and sign up (free tier is fine).
2. New → Web Service → connect your GitHub repo → select the `backend` folder as the root.
3. Environment: **Java**. Build command: `mvn clean install`. Start command: `java -jar target/gym-website-backend-1.0.0.jar`.
4. Under "Environment Variables", add:
   - `SPRING_PROFILES_ACTIVE` = `prod`
   - `JWT_SECRET` = a long random Base64 string (generate one — don't reuse the sample one in this repo)
   - `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` — from a database (see step 3)
5. Deploy. Render gives you a URL like `https://iron-forge-backend.onrender.com`.

## 3. Get a real database (also free)

Render, Railway, or PlanetScale all offer free MySQL/Postgres instances.
Whichever you pick, copy its connection URL/username/password into the
environment variables from step 2. (Note: if you use Postgres instead of
MySQL, you don't need any code changes — Spring Data JPA works with either;
just make sure the right driver dependency is in `pom.xml`.)

## 4. Point the frontend at your live backend

Open `frontend/config.js` and change one line:
```javascript
const API_BASE = "https://iron-forge-backend.onrender.com/api";
```
That's it — every file (`script.js`, `auth.js`) reads from this one constant.

## 5. Deploy the frontend (Vercel or Netlify)

1. Go to https://vercel.com (or netlify.com) and sign up.
2. New Project → import your GitHub repo → set the root directory to `frontend`.
3. No build command needed (it's plain HTML/CSS/JS) — deploy as-is.
4. You'll get a URL like `https://iron-forge.vercel.app`.

## 6. Final check

- Visit your live frontend URL.
- Try registering an account, logging in, and booking a free trial.
- Open the Network tab and confirm requests are going to your Render URL, not localhost.

## What to put on your resume

> Iron Forge — Full-stack gym website (Java Spring Boot, JWT auth, MySQL, vanilla JS)
> Live: https://iron-forge.vercel.app · Code: https://github.com/yourname/gym-website
