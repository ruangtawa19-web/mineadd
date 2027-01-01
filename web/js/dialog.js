// Dialog konfirmasi buatan sendiri: window.confirm diblokir di halaman claude.ai (sandbox).
export function confirmDialog(text, okLabel = "Ya, hapus") {
  return new Promise((resolve) => {
    const wrap = document.createElement("div");
    wrap.className = "modal";
    const box = document.createElement("div");
    box.className = "modal-box";
    box.setAttribute("role", "dialog");
    const p = document.createElement("p");
    p.textContent = text;
    const ok = document.createElement("button");
    ok.className = "danger";
    ok.id = "dialog-ok";
    ok.textContent = okLabel;
    const cancel = document.createElement("button");
    cancel.textContent = "Batal";
    const done = (v) => {
      wrap.remove();
      document.removeEventListener("keydown", onKey);
      resolve(v);
    };
    const onKey = (e) => e.key === "Escape" && done(false);
    ok.onclick = () => done(true);
    cancel.onclick = () => done(false);
    wrap.onclick = (e) => e.target === wrap && done(false);
    document.addEventListener("keydown", onKey);
    box.append(p, cancel, ok);
    wrap.append(box);
    document.body.append(wrap);
    cancel.focus();
  });
}
