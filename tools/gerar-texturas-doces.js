// Gera as texturas 16x16 do Pé de Moleque e do Brigadeiro.
// Uso: node tools/gerar-texturas-doces.js <caminho/png.js> <pasta textures>
const { encode } = require(process.argv[2]); const R = process.argv[3];
const img = () => ({ px: Array(256).fill(null), set(x, y, c) { if (x >= 0 && y >= 0 && x < 16 && y < 16) this.px[y * 16 + x] = c; } });
let seed = 11; const rnd = () => (seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
const save = (im, f) => encode(f, 16, 16, im.px);

// ---------- Pé de Moleque: barrinha de rapadura vista de cima e de lado, cheia de amendoins ----------
{
  const im = img();
  const Ct = [178, 100, 38], Cb = [212, 140, 62], Cf = [118, 58, 20], Cd = [70, 32, 10];
  const Al = [246, 220, 168], Am = [222, 178, 112], Ad = [160, 104, 52];
  const x0 = 1, x1 = 14, topo0 = 4, topo1 = 8, frente1 = 12;
  for (let y = topo0; y <= frente1; y++) for (let x = x0; x <= x1; x++) {
    // Tampa em caramelo claro; lateral da frente mais escura (fica na sombra)
    let c = y <= topo1 ? (rnd() < 0.12 ? Cb : Ct) : Cf;
    if (x === x0 || x === x1 || y === topo0 || y === frente1 || y === topo1 + 1) c = Cd; // contorno e quina
    im.set(x, y, c);
  }
  // Cantos arredondados
  for (const [x, y] of [[x0, topo0], [x1, topo0], [x0, frente1], [x1, frente1]]) im.set(x, y, null);
  // Amendoins na tampa: 2x2, claro em cima à esquerda, sombra embaixo à direita
  for (const [x, y] of [[2, 5], [5, 6], [8, 5], [11, 6], [6, 5], [12, 5], [3, 7], [9, 7]]) {
    im.set(x, y, Al); im.set(x + 1, y, Am); if (y + 1 <= topo1) { im.set(x, y + 1, Am); im.set(x + 1, y + 1, Ad); }
  }
  // Amendoins aparecendo na lateral
  for (const [x, y] of [[3, 10], [6, 11], [9, 10], [12, 11]]) { im.set(x, y, Am); im.set(x + 1, y, Ad); }
  save(im, R + '/item/pe_de_moleque.png');
}
// ---------- Brigadeiro: bolinha de chocolate com granulado, numa forminha rosa ----------
{
  const im = img();
  const Ch = [92, 50, 30], Cl = [130, 76, 46], Cd = [55, 28, 16], G = [40, 20, 12], Gl = [150, 95, 60];
  const P = [236, 120, 160], Pl = [250, 170, 200], Pd = [190, 80, 120];
  // Bola menor (raio 4), assentada na forminha
  const cx = 7.5, cy = 7.5, r = 4.2;
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const d = Math.hypot(x - cx, y - cy);
    if (d > r) continue;
    const luz = Math.hypot(x - 6, y - 5.5) < 1.3 ? Cl : null; // brilho no canto de cima
    im.set(x, y, d > r - 0.8 ? Cd : (luz || Ch));
  }
  // Granulado (pontinhos escuros e alguns claros)
  for (const [x, y, c] of [[8, 5, G], [10, 6, G], [6, 8, G], [9, 8, Gl], [7, 6, Gl], [5, 7, G], [8, 9, G], [10, 9, G]]) im.set(x, y, c);
  // Forminha de papel (y 10..14), com pregas alternando claro/escuro e mais larga em cima
  for (let y = 10; y <= 14; y++) {
    const m = y === 10 ? 2 : y >= 13 ? 4 : 3;
    for (let x = m; x <= 15 - m; x++) im.set(x, y, y === 14 ? Pd : (x % 2 ? P : Pl));
  }
  save(im, R + '/item/brigadeiro.png');
}
console.log('ok');
