// Cartridge (GPLv3): aponta o botão para o APK da versão mais nova e mostra os prints.
// As versões até a v1.0 eram pré-lançamento, e o link "releases/latest" do GitHub ignora pré-lançamentos:
// por isso a página pergunta à API pública do GitHub. Se falhar, o botão leva à lista de versões.
(function () {
  var REPO = "soujoaomoraes/Cartridge";

  fetch("https://api.github.com/repos/" + REPO + "/releases?per_page=20")
    .then(function (r) { return r.ok ? r.json() : []; })
    .then(function (releases) {
      for (var i = 0; i < releases.length; i++) {
        var rel = releases[i];
        if (rel.draft) continue;
        var apk = (rel.assets || []).filter(function (a) { return /^Cartridge-.*\.apk$/.test(a.name); })[0];
        if (!apk) continue; // releases só de núcleos não têm APK
        var botao = document.getElementById("baixar");
        botao.href = apk.browser_download_url;
        botao.textContent = "Baixar o APK " + rel.tag_name;
        var mb = Math.round(apk.size / 1048576);
        document.getElementById("versao").textContent =
          mb + " MB" + (rel.prerelease ? " · pré-lançamento" : "") + " · grátis, sem anúncios";
        return;
      }
    })
    .catch(function () { /* fica o link para a lista de versões */ });

  // Prints: a lista fica em prints.json, gerada junto com as imagens.
  fetch("prints.json")
    .then(function (r) { return r.ok ? r.json() : []; })
    .then(function (prints) {
      if (!prints.length) return;
      var galeria = document.getElementById("galeria");
      prints.forEach(function (p) {
        var img = document.createElement("img");
        img.src = p.arquivo;
        img.alt = p.descricao;
        img.loading = "lazy";
        galeria.appendChild(img);
      });
      document.getElementById("prints").hidden = false;
    })
    .catch(function () {});
})();
