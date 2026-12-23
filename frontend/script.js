// ---------------------------------------------------------------
// Iron Forge — frontend logic
// Talks to the Java (Spring Boot) backend at API_BASE (see config.js).
// If the API isn't running, each section falls back to static sample
// data so the page still looks complete when opened as a plain file.
// ---------------------------------------------------------------

// ---------- mobile nav ----------
const navToggle = document.getElementById("navToggle");
const navLinks = document.getElementById("navLinks");

navToggle.addEventListener("click", () => {
  const isOpen = navLinks.classList.toggle("open");
  navToggle.setAttribute("aria-expanded", String(isOpen));
});

navLinks.querySelectorAll("a").forEach(link => {
  link.addEventListener("click", () => {
    navLinks.classList.remove("open");
    navToggle.setAttribute("aria-expanded", "false");
  });
});

// ---------- static fallback data (mirrors ProgramController / TrainerController) ----------
const FALLBACK_PLANS = [
  { name: "Basic", price: 19, benefits: ["Gym floor access", "Locker room", "2 group classes/week"] },
  { name: "Standard", price: 34, benefits: ["Full gym access", "Unlimited group classes", "1 trainer check-in/month"] },
  { name: "Premium", price: 49, benefits: ["Full gym access", "Unlimited classes", "4 trainer sessions/month", "Nutrition plan"] }
];

const FALLBACK_TRAINERS = [
  { name: "John Carter", specialization: "Strength Training", experience: "8 Years", image: "john-carter.svg" },
  { name: "Maria Lopez", specialization: "Yoga & Mobility", experience: "6 Years", image: "maria-lopez.svg" },
  { name: "David Kim", specialization: "CrossFit", experience: "5 Years", image: "david-kim.svg" },
  { name: "Aisha Bello", specialization: "Weight Loss Coaching", experience: "7 Years", image: "aisha-bello.svg" }
];

// All trainer photos live in this folder — the API/fallback only give a filename.
const TRAINER_IMAGE_FOLDER = "images/trainers/";

const FALLBACK_PROGRAMS = [
  { name: "Weight Loss", duration: "45 min", difficulty: "Beginner" },
  { name: "Muscle Building", duration: "60 min", difficulty: "Intermediate" },
  { name: "Cardio", duration: "30 min", difficulty: "Beginner" },
  { name: "Yoga", duration: "50 min", difficulty: "All Levels" },
  { name: "CrossFit", duration: "60 min", difficulty: "Advanced" },
  { name: "Personal Training", duration: "45 min", difficulty: "All Levels" }
];

// ---------- helpers ----------
async function fetchJSON(url, fallback) {
  try {
    const res = await fetch(url);
    if (!res.ok) throw new Error("Bad response");
    return await res.json();
  } catch (err) {
    console.warn(`Falling back to static data for ${url}`, err);
    return fallback;
  }
}

function loadMeterHTML(litCount, total = 3) {
  let html = "";
  for (let i = 0; i < total; i++) {
    html += `<span class="${i < litCount ? "lit" : ""}"></span>`;
  }
  return html;
}

// ---------- render membership plans ----------
function renderPlans(plans) {
  const grid = document.getElementById("planGrid");
  grid.innerHTML = plans.map((plan, i) => `
    <div class="plan-card ${plan.name === "Standard" ? "featured" : ""}">
      <span class="plan-name">${plan.name}</span>
      <div class="plan-price">$${plan.price}<small>/month</small></div>
      <div class="load-meter" aria-label="Plan intensity ${i + 1} of ${plans.length}">
        ${loadMeterHTML(i + 1, plans.length)}
      </div>
      <ul class="plan-benefits">
        ${plan.benefits.map(b => `<li>${b}</li>`).join("")}
      </ul>
      <a href="#booking" class="btn btn-primary btn-block">Join Now</a>
    </div>
  `).join("");
}

// ---------- render trainers ----------
function renderTrainers(trainers) {
  const grid = document.getElementById("trainerGrid");
  grid.innerHTML = trainers.map(t => {
    const initials = t.name.split(" ").map(n => n[0]).join("");
    const src = t.image ? TRAINER_IMAGE_FOLDER + t.image : "";
    return `
    <div class="trainer-card">
      <div class="trainer-photo">
        <span class="trainer-fallback">${initials}</span>
        ${src ? `<img src="${src}" alt="${t.name}" loading="lazy" onerror="this.remove()">` : ""}
      </div>
      <div class="trainer-info">
        <h3>${t.name}</h3>
        <p class="trainer-spec">${t.specialization}</p>
        <p class="trainer-exp">${t.experience} experience</p>
      </div>
    </div>
  `;
  }).join("");
}

// ---------- render programs ----------
function renderPrograms(programs) {
  const grid = document.getElementById("programGrid");
  grid.innerHTML = programs.map(p => `
    <div class="program-card">
      <h3>${p.name}</h3>
      <div class="program-meta">
        <span>${p.duration}</span>
        <span>${p.difficulty}</span>
      </div>
    </div>
  `).join("");
}

async function loadContent() {
  const [plans, trainers, programs] = await Promise.all([
    fetchJSON(`${API_BASE}/plans`, FALLBACK_PLANS),
    fetchJSON(`${API_BASE}/trainers`, FALLBACK_TRAINERS),
    fetchJSON(`${API_BASE}/programs`, FALLBACK_PROGRAMS)
  ]);
  renderPlans(plans);
  renderTrainers(trainers);
  renderPrograms(programs);
}

loadContent();

// ---------- form handling ----------
function setStatus(el, message, isError) {
  el.textContent = message;
  el.classList.toggle("ok", !isError);
  el.classList.toggle("err", isError);
}

async function handleFormSubmit(form, endpoint, statusEl, successMessage) {
  form.addEventListener("submit", async (e) => {
    e.preventDefault();

    if (!form.checkValidity()) {
      form.reportValidity();
      return;
    }

    const data = Object.fromEntries(new FormData(form).entries());
    const submitBtn = form.querySelector("button[type=submit]");
    submitBtn.disabled = true;
    setStatus(statusEl, "Sending…", false);

    try {
      const res = await fetch(`${API_BASE}${endpoint}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data)
      });

      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message || "The server rejected the submission.");
      }

      form.reset();
      setStatus(statusEl, successMessage, false);
    } catch (err) {
      console.error(err);
      setStatus(
        statusEl,
        "Couldn't reach the server. Make sure the Java backend is running on localhost:8080, then try again.",
        true
      );
    } finally {
      submitBtn.disabled = false;
    }
  });
}

handleFormSubmit(
  document.getElementById("bookingForm"),
  "/booking",
  document.getElementById("bookingStatus"),
  "You're booked — we'll confirm by email shortly."
);

handleFormSubmit(
  document.getElementById("contactForm"),
  "/contact",
  document.getElementById("contactStatus"),
  "Message sent — we'll get back to you soon."
);
