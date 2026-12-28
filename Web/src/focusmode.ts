import { setCardAriaLive } from "./ui";
import { t } from "./i18n";

let overlay: HTMLElement | null = null;
let placeholder: Comment | null = null;
let openCardId: string | null = null;

function closeFocus() {
  if (!overlay || !placeholder || !openCardId) return;
  const card = overlay.querySelector(".card");
  if (card && placeholder.parentNode) {
    placeholder.parentNode.replaceChild(card, placeholder);
  }
  setCardAriaLive(openCardId, false);
  overlay.remove();
  overlay = null;
  placeholder = null;
  const lastId = openCardId;
  openCardId = null;
  document.querySelector<HTMLElement>(`#card-${lastId} [data-role="focus-btn"]`)?.focus();
}

function openFocus(card: HTMLElement) {
  const id = card.dataset.cardId;
  if (!id) return;
  placeholder = document.createComment("focus-placeholder");
  card.replaceWith(placeholder);

  overlay = document.createElement("div");
  overlay.className = "focus-overlay";
  overlay.setAttribute("role", "dialog");
  overlay.setAttribute("aria-modal", "true");

  const closeBtn = document.createElement("button");
  closeBtn.className = "focus-close";
  closeBtn.id = `focus-btn-return-${id}`;
  closeBtn.textContent = t("✕ Close");
  closeBtn.setAttribute("aria-label", t("Close expanded view"));
  closeBtn.addEventListener("click", closeFocus);

  overlay.appendChild(closeBtn);
  overlay.appendChild(card);
  document.body.appendChild(overlay);
  openCardId = id;
  setCardAriaLive(id, true);
  closeBtn.focus();
}

export function initFocusMode() {
  document.addEventListener("click", (e) => {
    const btn = (e.target as HTMLElement).closest<HTMLElement>('[data-role="focus-btn"]');
    if (btn) {
      const card = btn.closest<HTMLElement>(".card");
      if (card) openFocus(card);
      return;
    }
    if (overlay && e.target === overlay) closeFocus();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && overlay) closeFocus();
    if (e.key === "Tab" && overlay) {
      const items = Array.from(
        overlay.querySelectorAll<HTMLElement>("button, [href], input, select")
      ).filter((el) => el.offsetParent !== null);
      if (!items.length) return;
      const first = items[0];
      const last = items[items.length - 1];
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
      }
    }
  });
}
