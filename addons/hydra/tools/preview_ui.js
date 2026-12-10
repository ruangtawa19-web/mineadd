// Pengganti @minecraft/server-ui untuk preview: form ActionFormData digambar oleh halaman preview
// (globalThis.__MCFORM), meniru tampilan form Bedrock dan layar sihir dari resource_pack/ui/server_form.json.
export class ActionFormData {
  constructor() { this.t = ""; this.b = ""; this.buttons = []; }
  title(t) { this.t = t; return this; }
  body(b) { this.b = b; return this; }
  button(text, icon) { this.buttons.push({ text, icon }); return this; }
  show() { return globalThis.__MCFORM ? globalThis.__MCFORM(this) : Promise.resolve({ canceled: true }); }
}
