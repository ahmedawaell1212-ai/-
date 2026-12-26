(() => {
  const KEYS = {
    brands: "mulhim_web_brands",
    assets: "mulhim_web_assets",
    apiKey: "mulhim_web_gemini_key",
    model: "mulhim_web_gemini_model",
  };

  const VALID_MODELS = [
    "gemini-4-carbon",
    "gemini-4-neon",
    "gemini-helium",
    "gemini-3.5-flash-lite",
  ];

  const MODEL_META = {
    "gemini-4-carbon": {
      shortLabel: "Carbon عميق",
      label: "Gemini 4 Carbon • تفكير عميق للخطط الكبرى",
      thinkingLevel: "MEDIUM",
    },
    "gemini-4-neon": {
      shortLabel: "Neon متقدم",
      label: "Gemini 4 Neon • مهام تفاعلية معقدة وحملات",
      thinkingLevel: "LOW",
    },
    "gemini-helium": {
      shortLabel: "Helium عام",
      label: "Gemini Helium • متوازن للمهام العامة وبناء الهوية",
      thinkingLevel: "LOW",
    },
    "gemini-3.5-flash-lite": {
      shortLabel: "Flash سريع",
      label: "Gemini 3.5 Flash-Lite • فائق السرعة للردود الفورية",
      thinkingLevel: "MINIMAL",
    },
  };

  const CHAT_ROLES = {
    CREATIVE_DIRECTOR: {
      label: "المدير الإبداعي",
      recommendedModel: "gemini-helium",
      system:
        "أنت «ملهم»، مخرج إبداعي (Creative Director) عربي بخبرة 15 عاماً في بناء العلامات التجارية والإعلانات المؤثرة. قدّم أفكاراً أصلية قابلة للتنفيذ وتوجيهات بصرية واضحة بدون حشو.",
      starters: [
        "خطة إطلاق لمدة أسبوعين",
        "كيف أميز براندي عن المنافسين؟",
        "فكرة ريلز فيرال بدون ظهور",
        "اقترح شعار وهوية صوتية لبراند جديد",
      ],
    },
    MARKET_STRATEGIST: {
      label: "محلل استراتيجي",
      recommendedModel: "gemini-4-carbon",
      system:
        "أنت كبير استراتيجيي السوق والتسويق. حلّل التحديات بعمق منطقي خطوة بخطوة: سيكولوجية الجمهور، التموضع التنافسي، التسعير، قمع المبيعات (Funnel)، ومؤشرات الأداء القابلة للقياس.",
      starters: [
        "حلّل تموضع براندي ضد المنافسين",
        "استراتيجية تسعير ترفع هامش الربح",
        "قسّم ميزانية إعلانات 1000$ بذكاء",
        "لماذا تنخفض نسبة التحويل في متجري؟",
      ],
    },
    COPYWRITER: {
      label: "كاتب إعلانات",
      recommendedModel: "gemini-4-neon",
      system:
        "أنت كاتب إعلانات تحويلي محترف (Direct-Response Copywriter) متخصص في السوق العربي. اكتب نصوصاً قوية باستخدام AIDA و PAS و BAB مع هوك قوي في أول 3 ثوانٍ وCTA واضح.",
      starters: [
        "عالج اعتراض: السعر غالي",
        "اكتب 3 إعلانات إنستغرام بأسلوب PAS",
        "صِغ صفحة هبوط قصيرة تبيع عرضي",
        "حسّن هذا النص ليصبح أكثر إقناعاً",
      ],
    },
    QUICK_ASSISTANT: {
      label: "مساعد سريع",
      recommendedModel: "gemini-3.5-flash-lite",
      system:
        "أنت مساعد تسويقي فائق السرعة لبراند عربي. أعطِ إجابات مركزة ومختصرة جداً وجاهزة للنسخ والنشر الفوري بدون مقدمات طويلة.",
      starters: [
        "5 كابشن قصيرة لبوست اليوم",
        "10 هاشتاجات عربية مناسبة لمجالي",
        "رد لبق على تعليق: بكم السعر؟",
        "3 عناوين إعلانية سريعة لخصم 20%",
      ],
    },
  };

  let labMode = "campaign";
  let lastLabOutput = { title: "", text: "", type: "CAMPAIGN", platform: "" };
  let lastVisualOutput = { title: "", text: "", type: "AUDIT" };
  let selectedVisualImage = null; // { base64, mime }
  let selectedChatImage = null; // { base64, mime, dataUrl }
  let chatHistory = [];
  let currentChatRole = "CREATIVE_DIRECTOR";
  let currentChatModel = "gemini-helium";
  let isLabBusy = false;
  let isVisualBusy = false;
  let isChatBusy = false;
  let isMusicBusy = false;

  // Music Studio state (Lyria 4 / 3.5 / 3 Clip)
  let currentMusicModel = "lyria-4";
  let musicRefAudio = null; // { base64, mime, name }
  let musicRefImage = null; // { base64, mime }
  let musicHistory = [];
  let musicTurnCount = 0;
  let lastMusicTrack = null; // { blobUrl, ext, mime, prompt, lyrics, modelId }

  const $ = (id) => document.getElementById(id);

  const loadJson = (key, fallback) => {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  };

  const saveJson = (key, value) => {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch {
      showToast("تعذر الحفظ المحلي — مساحة المتصفح ممتلئة");
    }
  };

  const getValidModel = () => {
    const saved = localStorage.getItem(KEYS.model) || "";
    if (VALID_MODELS.includes(saved)) return saved;
    localStorage.setItem(KEYS.model, "gemini-helium");
    return "gemini-helium";
  };

  const showToast = (msg) => {
    const el = $("toast");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => el.classList.add("hidden"), 3000);
  };

  // Works on both HTTPS and file:// opened directly on a laptop
  const copyTextSafe = async (text) => {
    if (!text) return;
    try {
      if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(text);
        showToast("تم النسخ إلى الحافظة");
        return;
      }
    } catch {
      // Fall through to execCommand fallback
    }
    const ta = document.createElement("textarea");
    ta.value = text;
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    try {
      document.execCommand("copy");
      showToast("تم النسخ إلى الحافظة");
    } catch {
      showToast("تعذر النسخ تلقائياً، حدد النص يدوياً");
    } finally {
      ta.remove();
    }
  };

  const getBrands = () => loadJson(KEYS.brands, []);
  const getAssets = () => loadJson(KEYS.assets, []);
  const getActiveBrand = () => {
    const list = getBrands();
    return list.find((b) => b.active) || list[0] || null;
  };

  const brandPromptContext = () => {
    const b = getActiveBrand();
    if (!b) return "براند عربي حديث (لا يوجد ملف براند محدد بعد).";
    return [
      `اسم البراند: ${b.name}`,
      `المجال: ${b.industry}`,
      b.slogan ? `الشعار اللفظي: ${b.slogan}` : "",
      b.audience ? `الجمهور المستهدف: ${b.audience}` : "",
      `نبرة الصوت: ${b.tone}`,
      `اللهجة: ${b.dialect}`,
    ]
      .filter(Boolean)
      .join("\n");
  };

  const refreshHeaderStatus = () => {
    const active = getActiveBrand();
    $("activeBrandChip").textContent = active ? `البراند النشط: ${active.name}` : "لا يوجد براند نشط بعد";
    $("heroBrandBadge").textContent = active ? `البراند النشط: ${active.name}` : "ابدأ ببناء هوية براندك";
    $("heroTitle").textContent = active && active.slogan ? active.slogan : "كل قوى الذكاء الاصطناعي لإعلاناتك";
    $("heroAssetsCount").textContent = `${getAssets().length} أصل محفوظ`;

    const hasKey = Boolean((localStorage.getItem(KEYS.apiKey) || "").trim());
    const keyChip = $("apiKeyStatusChip");
    keyChip.textContent = hasKey ? "مفتاح AI: متصل ✓" : "مفتاح AI: غير مضاف";
    keyChip.classList.toggle("ok", hasKey);
    keyChip.classList.toggle("subtle", !hasKey);
  };

  const switchTab = (tabId) => {
    document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b.dataset.tab === tabId));
    document.querySelectorAll(".tab-panel").forEach((p) => p.classList.toggle("active", p.id === `tab-${tabId}`));
  };

  const setLabMode = (mode) => {
    labMode = mode;
    document.querySelectorAll("#labModeRow .chip").forEach((c) => c.classList.toggle("active", c.dataset.mode === mode));
  };

  const readFileAsDataUrl = (file) =>
    new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result || ""));
      reader.onerror = () => reject(new Error("تعذر قراءة الملف"));
      reader.readAsDataURL(file);
    });

  const base64ToUint8 = (b64) => {
    const binary = atob(b64);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return bytes;
  };

  const isTransientStatus = (status, body) => {
    if (status === 429 || status === 503 || status === 504) return true;
    const lower = (body || "").toLowerCase();
    return lower.includes("overloaded") || lower.includes("high demand") || lower.includes("resource_exhausted");
  };

  const requireApiKey = () => {
    const apiKey = (localStorage.getItem(KEYS.apiKey) || "").trim();
    if (!apiKey) {
      openSettings();
      throw new Error("يرجى إدخال مفتاح Gemini API في نافذة الإعدادات لتشغيل الذكاء الاصطناعي من المتصفح.");
    }
    return apiKey;
  };

  async function callGemini({
    prompt,
    model = getValidModel(),
    systemText = "أنت «ملهم»، خبير استراتيجي ومخرج إبداعي عربي متخصص في بناء العلامات التجارية وصناعة الإعلانات عالية التحويل.",
    imageBase64 = null,
    imageMime = "image/jpeg",
    history = [],
  }) {
    const apiKey = requireApiKey();
    const parts = [{ text: prompt }];
    if (imageBase64) {
      parts.push({ inline_data: { mime_type: imageMime, data: imageBase64 } });
    }
    const contents = [...history, { role: "user", parts }];

    const invoke = async (targetModel) => {
      const meta = MODEL_META[targetModel] || MODEL_META["gemini-helium"];
      const res = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(targetModel)}:generateContent?key=${encodeURIComponent(apiKey)}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: systemText }] },
            contents,
            generationConfig: {
              thinkingConfig: { thinkingLevel: meta.thinkingLevel },
            },
          }),
        }
      );
      if (!res.ok) {
        const errBody = await res.text();
        const err = new Error(`فشل الاتصال بالنموذج (${res.status}): ${errBody.slice(0, 220)}`);
        err.status = res.status;
        err.raw = errBody;
        throw err;
      }
      const data = await res.json();
      const text = data?.candidates?.[0]?.content?.parts
        ?.filter((p) => !p.thought && typeof p.text === "string")
        .map((p) => p.text)
        .join("")
        .trim();
      if (!text) throw new Error("لم يرجع النموذج نصاً.");
      return { text, usedModel: targetModel };
    };

    try {
      return await invoke(model);
    } catch (err) {
      if (model !== "gemini-3.5-flash-lite" && isTransientStatus(err.status, err.raw)) {
        return await invoke("gemini-3.5-flash-lite");
      }
      throw err;
    }
  }

  async function callLyria({
    modelId,
    prompt,
    preferWav,
    instrumentalOnly,
    refAudio = null,
    refImage = null,
    history = [],
  }) {
    const apiKey = requireApiKey();
    const brandCtx = getActiveBrand()
      ? ` Brand context: ${getActiveBrand().name} (${getActiveBrand().industry}), tone: ${getActiveBrand().tone}.`
      : "";
    const modeNote = instrumentalOnly ? " Purely instrumental, no vocals or singing." : "";
    const fmtNote =
      modelId === "lyria-4" && preferWav
        ? " Output uncompressed 48kHz stereo WAV audio."
        : modelId === "lyria-3-clip-preview"
          ? " Create a crisp 30-second loopable ad music clip."
          : "";
    const fullPrompt = `${prompt}${modeNote}${fmtNote}${brandCtx}`.trim();

    const parts = [];
    if (refImage && modelId === "lyria-3.5") {
      parts.push({ inline_data: { mime_type: refImage.mime, data: refImage.base64 } });
    }
    if (refAudio && modelId === "lyria-4") {
      parts.push({ inline_data: { mime_type: refAudio.mime, data: refAudio.base64 } });
    }
    parts.push({ text: fullPrompt });

    const userContent = { role: "user", parts };
    const contents = [...history, userContent];

    // NOTE: Do NOT set response_mime_type to "audio/wav" (rejected by API validation).
    const res = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(modelId)}:generateContent?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents,
          generationConfig: {
            responseModalities: ["AUDIO", "TEXT"],
          },
        }),
      }
    );

    if (!res.ok) {
      const errBody = await res.text();
      throw new Error(`فشل إنتاج الموسيقى (${res.status}): ${errBody.slice(0, 260)}`);
    }

    const data = await res.json();
    const modelContent = data?.candidates?.[0]?.content;
    if (!modelContent?.parts?.length) {
      throw new Error(`لم يُرجِع نموذج ${modelId} أي محتوى صوتي.`);
    }

    const audioPart = modelContent.parts.find(
      (p) => (p.inlineData?.data || p.inline_data?.data)
    );
    if (!audioPart) {
      throw new Error(`لم يتم العثور على ملف صوتي في رد ${modelId}. جرّب وصفاً أوضح.`);
    }

    const inline = audioPart.inlineData || audioPart.inline_data;
    const rawBytes = base64ToUint8(inline.data);
    const hasRiff =
      rawBytes.length >= 4 &&
      rawBytes[0] === 0x52 &&
      rawBytes[1] === 0x49 &&
      rawBytes[2] === 0x46 &&
      rawBytes[3] === 0x46;
    const mime = (inline.mimeType || inline.mime_type || "").trim() || (hasRiff ? "audio/wav" : "audio/mpeg");
    const isWav = hasRiff || mime.toLowerCase().includes("wav");
    const ext = isWav ? "wav" : mime.includes("ogg") ? "ogg" : "mp3";

    const lyrics = modelContent.parts
      .filter((p) => typeof p.text === "string" && !p.thought)
      .map((p) => p.text.trim())
      .join("\n")
      .trim();

    return {
      bytes: rawBytes,
      mime,
      ext,
      lyrics,
      userContent,
      modelContent,
    };
  }

  // Render Brands & Assets
  const renderBrands = () => {
    const container = $("brandsList");
    container.textContent = "";
    const brands = getBrands();
    if (!brands.length) {
      const empty = document.createElement("div");
      empty.className = "item-card muted";
      empty.textContent = "لا يوجد براند مسجل بعد. أضف براندك من النموذج أعلاه.";
      container.appendChild(empty);
      return;
    }
    brands.forEach((b) => {
      const card = document.createElement("div");
      card.className = `item-card ${b.active ? "active-brand" : ""}`;

      const top = document.createElement("div");
      top.className = "row-between";
      const info = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `${b.name}${b.active ? " ✓" : ""}`;
      const sub = document.createElement("div");
      sub.className = "muted";
      sub.textContent = `${b.industry} • ${b.dialect}`;
      info.append(title, sub);

      const actions = document.createElement("div");
      actions.className = "action-bar";
      if (!b.active) {
        const useBtn = document.createElement("button");
        useBtn.className = "ghost-btn";
        useBtn.textContent = "تفعيل";
        useBtn.onclick = () => {
          const next = getBrands().map((item) => ({ ...item, active: item.id === b.id }));
          saveJson(KEYS.brands, next);
          refreshHeaderStatus();
          renderBrands();
          showToast("تم تفعيل البراند");
        };
        actions.appendChild(useBtn);
      }
      const delBtn = document.createElement("button");
      delBtn.className = "ghost-btn";
      delBtn.textContent = "حذف";
      delBtn.onclick = () => {
        saveJson(KEYS.brands, getBrands().filter((item) => item.id !== b.id));
        refreshHeaderStatus();
        renderBrands();
      };
      actions.appendChild(delBtn);

      top.append(info, actions);
      card.appendChild(top);
      if (b.slogan) {
        const s = document.createElement("div");
        s.textContent = `«${b.slogan}»`;
        card.appendChild(s);
      }
      container.appendChild(card);
    });
  };

  const renderAssets = () => {
    const container = $("assetsList");
    container.textContent = "";
    const q = $("librarySearchInput").value.trim().toLowerCase();
    const assets = getAssets().filter(
      (a) =>
        !q ||
        (a.title || "").toLowerCase().includes(q) ||
        (a.content || "").toLowerCase().includes(q)
    );
    if (!assets.length) {
      const empty = document.createElement("div");
      empty.className = "item-card muted";
      empty.textContent = "مكتبتك فارغة حالياً. احفظ أي حملة أو نص إعلاني ليظهر هنا.";
      container.appendChild(empty);
      return;
    }
    assets.forEach((a) => {
      const card = document.createElement("div");
      card.className = "item-card";
      const head = document.createElement("div");
      head.className = "row-between";
      const title = document.createElement("strong");
      title.textContent = a.title;
      const meta = document.createElement("span");
      meta.className = "muted";
      meta.textContent = `${a.type}${a.platform ? " • " + a.platform : ""}`;
      head.append(title, meta);

      const body = document.createElement("pre");
      body.className = "result-text muted";
      body.textContent = a.content.slice(0, 420) + (a.content.length > 420 ? "..." : "");

      const actions = document.createElement("div");
      actions.className = "action-bar";
      const copyBtn = document.createElement("button");
      copyBtn.className = "ghost-btn";
      copyBtn.textContent = "📋 نسخ";
      copyBtn.onclick = () => copyTextSafe(a.content);
      const delBtn = document.createElement("button");
      delBtn.className = "ghost-btn";
      delBtn.textContent = "حذف";
      delBtn.onclick = () => {
        saveJson(KEYS.assets, getAssets().filter((item) => item.id !== a.id));
        renderAssets();
        refreshHeaderStatus();
      };
      actions.append(copyBtn, delBtn);

      card.append(head, body, actions);
      container.appendChild(card);
    });
  };

  const addAsset = ({ type, platform, title, content }) => {
    const active = getActiveBrand();
    const list = [
      {
        id: `a_${Date.now()}`,
        brandName: active ? active.name : "",
        type,
        platform,
        title,
        content,
        createdAt: new Date().toISOString(),
      },
      ...getAssets(),
    ];
    saveJson(KEYS.assets, list);
    renderAssets();
    refreshHeaderStatus();
    showToast("تم الحفظ في المكتبة المحلية ⭐");
  };

  const speakArabic = (text) => {
    if (!("speechSynthesis" in window)) {
      showToast("متصفحك لا يدعم القراءة الصوتية");
      return;
    }
    window.speechSynthesis.cancel();
    const clean = text.replace(/[#*_`~>•🎯💡🚀👥💰🔥✨📝👉📅📊⚡🧪✅⚠️✍️🎵]/g, " ").trim();
    const u = new SpeechSynthesisUtterance(clean.slice(0, 1800));
    u.lang = "ar";
    window.speechSynthesis.speak(u);
  };

  // Chat UI helpers
  const appendChatBubble = (role, text, { roleLabel = "", modelBadge = "", imageDataUrl = null, showActions = false } = {}) => {
    const wrap = document.createElement("div");
    wrap.className = `bubble ${role}`;

    if (role === "model" && (roleLabel || modelBadge)) {
      const badges = document.createElement("div");
      badges.className = "bubble-badges";
      if (roleLabel) {
        const rb = document.createElement("span");
        rb.className = "mini-badge";
        rb.textContent = roleLabel;
        badges.appendChild(rb);
      }
      if (modelBadge) {
        const mb = document.createElement("span");
        mb.className = "mini-badge teal";
        mb.textContent = modelBadge;
        badges.appendChild(mb);
      }
      wrap.appendChild(badges);
    }

    if (imageDataUrl) {
      const img = document.createElement("img");
      img.src = imageDataUrl;
      img.className = "image-preview";
      img.alt = "صورة مرفقة";
      wrap.appendChild(img);
    }

    const body = document.createElement("div");
    body.className = "bubble-text";
    body.textContent = text;
    wrap.appendChild(body);

    const actions = document.createElement("div");
    actions.className = "bubble-actions";
    if (!showActions) actions.classList.add("hidden");

    const copyBtn = document.createElement("button");
    copyBtn.className = "mini-action";
    copyBtn.textContent = "📋 نسخ";
    copyBtn.onclick = () => copyTextSafe(body.textContent);

    const speakBtn = document.createElement("button");
    speakBtn.className = "mini-action";
    speakBtn.textContent = "🔊 استمع";
    speakBtn.onclick = () => speakArabic(body.textContent);

    const saveBtn = document.createElement("button");
    saveBtn.className = "mini-action";
    saveBtn.textContent = "⭐ حفظ";
    saveBtn.onclick = () =>
      addAsset({
        type: "CHAT_NOTE",
        platform: `${roleLabel || "مستشار ملهم"} • ${modelBadge}`,
        title: (body.textContent.split("\n")[0] || "استشارة").slice(0, 44),
        content: body.textContent,
      });

    actions.append(copyBtn, speakBtn, saveBtn);
    wrap.appendChild(actions);

    $("chatMessages").appendChild(wrap);
    $("chatMessages").scrollTop = $("chatMessages").scrollHeight;
    return { wrap, body, actions, badgesContainer: wrap.querySelector(".bubble-badges") };
  };

  const renderChatHeaderAndStarters = () => {
    const roleCfg = CHAT_ROLES[currentChatRole];
    const modelCfg = MODEL_META[currentChatModel];
    $("chatHeaderTitle").textContent = `مستشار مُلهِم • ${roleCfg.label}`;
    $("chatHeaderSub").textContent = modelCfg.label;

    document.querySelectorAll("#chatRoleRow .chip").forEach((c) =>
      c.classList.toggle("active", c.dataset.role === currentChatRole)
    );
    document.querySelectorAll("#chatModelRow .chip").forEach((c) =>
      c.classList.toggle("active", c.dataset.model === currentChatModel)
    );

    const starterRow = $("chatStarterRow");
    starterRow.textContent = "";
    roleCfg.starters.forEach((txt) => {
      const btn = document.createElement("button");
      btn.className = "chip sm";
      btn.textContent = txt;
      btn.onclick = () => {
        if (!isChatBusy) sendChat(txt);
      };
      starterRow.appendChild(btn);
    });
  };

  // Wire Navigation
  document.querySelectorAll(".nav-btn").forEach((btn) =>
    btn.addEventListener("click", () => switchTab(btn.dataset.tab))
  );
  document.querySelectorAll(".tool-card").forEach((card) =>
    card.addEventListener("click", () => {
      switchTab(card.dataset.goto);
      if (card.dataset.goto === "lab" && card.dataset.mode) setLabMode(card.dataset.mode);
    })
  );
  document.querySelectorAll("#labModeRow .chip").forEach((chip) =>
    chip.addEventListener("click", () => setLabMode(chip.dataset.mode))
  );

  // Settings Modal (Escape + backdrop close)
  const openSettings = () => {
    $("apiKeyInput").value = localStorage.getItem(KEYS.apiKey) || "";
    $("modelSelect").value = getValidModel();
    $("settingsModal").classList.remove("hidden");
  };
  const closeSettings = () => $("settingsModal").classList.add("hidden");

  $("openSettingsBtn").onclick = openSettings;
  $("openSettingsBtnMobile").onclick = openSettings;
  $("closeSettingsBtn").onclick = closeSettings;
  $("settingsModal").addEventListener("click", (e) => {
    if (e.target === $("settingsModal")) closeSettings();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") closeSettings();
  });

  $("saveApiKeyBtn").onclick = () => {
    const key = $("apiKeyInput").value.trim();
    const model = $("modelSelect").value;
    if (key) localStorage.setItem(KEYS.apiKey, key);
    else localStorage.removeItem(KEYS.apiKey);
    localStorage.setItem(KEYS.model, model);
    currentChatModel = model;
    renderChatHeaderAndStarters();
    refreshHeaderStatus();
    closeSettings();
    showToast("تم حفظ إعدادات الذكاء الاصطناعي");
  };
  $("clearApiKeyBtn").onclick = () => {
    localStorage.removeItem(KEYS.apiKey);
    $("apiKeyInput").value = "";
    refreshHeaderStatus();
    showToast("تم مسح المفتاح");
  };

  // Lab Generation
  $("labGenerateBtn").onclick = async () => {
    if (isLabBusy) return;
    const offer = $("labOfferInput").value.trim();
    if (!offer) return showToast("اكتب وصف المنتج أو العرض أولاً");
    const platform = $("labPlatform").value;
    const dialect = $("labDialect").value;

    const taskMap = {
      campaign: `صمّم خطة حملة إعلانية كاملة (اسم الحملة، الزاوية الإبداعية، الجمهور المستهدف، توزيع الميزانية، 3 هوكس، 3 عناوين، النص الإعلاني الأساسي، CTA، خطة نشر، ومؤشرات KPIs).`,
      copy: `اكتب نسخة إعلانية عالية التحويل باستخدام AIDA جاهزة للنشر مع عنوان وCTA و5 هاشتاجات.`,
      hooks: `ابتكر 5 هوكس توقف التمرير في أول 3 ثوانٍ لاختبار A/B مع توضيح الزاوية النفسية لكل هوك ونصيحة للاختبار.`,
      script: `اكتب سكربت فيديو 30 ثانية جاهز للتصوير والتعليق الصوتي مقسم زمنياً (هوك، مشكلة، حل، CTA).`,
    };

    isLabBusy = true;
    $("labGenerateBtn").disabled = true;
    $("labResultCard").classList.remove("hidden");
    $("labResultMeta").textContent = "جارٍ التوليد بالذكاء الاصطناعي...";
    $("labResultText").textContent = "";

    try {
      const prompt = `${taskMap[labMode]}\nالمنصة: ${platform}\nاللهجة: ${dialect}\nبيانات البراند:\n${brandPromptContext()}\nالمنتج/العرض: ${offer}`;
      const { text, usedModel } = await callGemini({ prompt });
      const title = `${platform} - ${offer.slice(0, 32)}`;
      lastLabOutput = { title, text, type: labMode.toUpperCase(), platform };
      $("labResultMeta").textContent = `${labMode.toUpperCase()} • ${platform} • ${MODEL_META[usedModel]?.shortLabel || usedModel}`;
      $("labResultText").textContent = text;
    } catch (err) {
      $("labResultMeta").textContent = "تعذر التوليد";
      $("labResultText").textContent = err.message;
    } finally {
      isLabBusy = false;
      $("labGenerateBtn").disabled = false;
    }
  };

  $("labCopyBtn").onclick = () => copyTextSafe(lastLabOutput.text);
  $("labSpeakBtn").onclick = () => speakArabic(lastLabOutput.text);
  $("labStopSpeakBtn").onclick = () => window.speechSynthesis?.cancel();
  $("labSaveBtn").onclick = () => {
    if (lastLabOutput.text) addAsset(lastLabOutput);
  };

  // Visual Studio
  $("visualFileInput").onchange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const url = await readFileAsDataUrl(file);
      selectedVisualImage = { base64: url.split(",")[1] || "", mime: file.type || "image/jpeg" };
      $("visualPreview").src = url;
      $("visualPreviewWrap").classList.remove("hidden");
    } catch (err) {
      showToast(err.message);
    }
  };
  $("clearVisualImageBtn").onclick = () => {
    selectedVisualImage = null;
    $("visualFileInput").value = "";
    $("visualPreviewWrap").classList.add("hidden");
  };

  $("enhancePromptBtn").onclick = async () => {
    if (isVisualBusy) return;
    const idea = $("visualNoteInput").value.trim();
    if (!idea) return showToast("اكتب وصف الصورة أولاً");
    isVisualBusy = true;
    $("enhancePromptBtn").disabled = true;
    $("analyzeImageBtn").disabled = true;
    $("visualResultCard").classList.remove("hidden");
    $("visualResultMeta").textContent = "جارٍ تحسين برومبت التصميم...";
    $("visualResultText").textContent = "";
    try {
      const { text } = await callGemini({
        prompt: `حوّل فكرة الإعلان التالية إلى برومبت تصوير إعلاني احترافي بالإنجليزية (بدون نصوص داخل الصورة) مناسب لأدوات توليد الصور:\n${idea}\nسياق البراند:\n${brandPromptContext()}`,
      });
      lastVisualOutput = { title: `برومبت تصميم: ${idea.slice(0, 26)}`, text, type: "IMAGE_PROMPT" };
      $("visualResultMeta").textContent = "برومبت احترافي جاهز للتصميم";
      $("visualResultText").textContent = text;
    } catch (err) {
      $("visualResultMeta").textContent = "تعذر تحسين البرومبت";
      $("visualResultText").textContent = err.message;
    } finally {
      isVisualBusy = false;
      $("enhancePromptBtn").disabled = false;
      $("analyzeImageBtn").disabled = false;
    }
  };

  $("analyzeImageBtn").onclick = async () => {
    if (isVisualBusy) return;
    if (!selectedVisualImage) return showToast("اختر صورة منتج أو إعلان أولاً");
    const note = $("visualNoteInput").value.trim();
    isVisualBusy = true;
    $("enhancePromptBtn").disabled = true;
    $("analyzeImageBtn").disabled = true;
    $("visualResultCard").classList.remove("hidden");
    $("visualResultMeta").textContent = "جارٍ تحليل الإعلان بصرياً...";
    $("visualResultText").textContent = "";
    try {
      const { text, usedModel } = await callGemini({
        prompt: `حلل هذه الصورة كمدير إبداعي وأعطني: تقييم من 100 (البصريات، وضوح الرسالة، التحويل)، 3 نقاط قوة، 3 تحسينات سريعة، ونسخة إعلانية عربية محسنة.\nملاحظة: ${note}\nالبراند:\n${brandPromptContext()}`,
        imageBase64: selectedVisualImage.base64,
        imageMime: selectedVisualImage.mime,
      });
      lastVisualOutput = { title: "تحليل صورة إعلانية", text, type: "AUDIT" };
      $("visualResultMeta").textContent = `تقرير تحليل الإعلان • ${MODEL_META[usedModel]?.shortLabel || usedModel}`;
      $("visualResultText").textContent = text;
    } catch (err) {
      $("visualResultMeta").textContent = "تعذر تحليل الصورة";
      $("visualResultText").textContent = err.message;
    } finally {
      isVisualBusy = false;
      $("enhancePromptBtn").disabled = false;
      $("analyzeImageBtn").disabled = false;
    }
  };

  $("visualCopyBtn").onclick = () => copyTextSafe(lastVisualOutput.text);
  $("visualSaveBtn").onclick = () => {
    if (lastVisualOutput.text) addAsset({ ...lastVisualOutput, platform: "Visual Studio" });
  };

  // Music Studio (Lyria 4 / 3.5 / 3 Clip)
  const updateMusicModelUi = (modelId) => {
    currentMusicModel = modelId;
    document.querySelectorAll("#musicModelRow .music-model-card").forEach((c) =>
      c.classList.toggle("active", c.dataset.model === modelId)
    );
    $("musicWavToggleWrap").classList.toggle("hidden", modelId !== "lyria-4");
    $("musicRefAudioWrap").classList.toggle("hidden", modelId !== "lyria-4");
    $("musicRefImageWrap").classList.toggle("hidden", modelId !== "lyria-3.5");
    if (modelId !== "lyria-4") {
      musicHistory = [];
      musicTurnCount = 0;
    }
  };
  document.querySelectorAll("#musicModelRow .music-model-card").forEach((card) =>
    card.addEventListener("click", () => updateMusicModelUi(card.dataset.model))
  );
  document.querySelectorAll("#musicMoodChips .chip").forEach((chip) =>
    chip.addEventListener("click", () => {
      const cur = $("musicPromptInput").value.trim();
      $("musicPromptInput").value = cur ? `${cur}, ${chip.dataset.mood}` : chip.dataset.mood;
    })
  );
  document.querySelectorAll("#musicQuickEditChips .chip").forEach((chip) =>
    chip.addEventListener("click", () => {
      $("musicEditInput").value = chip.dataset.edit;
    })
  );

  $("musicRefAudioInput").onchange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 18 * 1024 * 1024) {
      e.target.value = "";
      return showToast("حجم الملف الصوتي يتجاوز 18 ميجابايت");
    }
    try {
      const url = await readFileAsDataUrl(file);
      musicRefAudio = { base64: url.split(",")[1] || "", mime: file.type || "audio/mpeg", name: file.name };
      $("musicRefAudioName").textContent = `تم إرفاق: ${file.name}`;
    } catch (err) {
      showToast(err.message);
    }
  };

  $("musicRefImageInput").onchange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const url = await readFileAsDataUrl(file);
      musicRefImage = { base64: url.split(",")[1] || "", mime: file.type || "image/jpeg" };
      $("musicRefImagePreview").src = url;
      $("musicRefImagePreview").classList.remove("hidden");
    } catch (err) {
      showToast(err.message);
    }
  };

  const runMusicGeneration = async (promptText, isMultiTurnEdit = false) => {
    if (isMusicBusy) return;
    const clean = promptText.trim();
    if (!clean) return showToast("اكتب وصف الموسيقى أو التعديل أولاً");

    isMusicBusy = true;
    $("musicGenerateBtn").disabled = true;
    $("musicApplyEditBtn").disabled = true;
    $("musicResultCard").classList.remove("hidden");
    $("musicAudioPlayer").classList.add("hidden");
    $("musicLyricsText").classList.add("hidden");
    $("musicResultMeta").textContent = isMultiTurnEdit
      ? `جارٍ تعديل المقطع الموسيقي عبر ${currentMusicModel}...`
      : `جارٍ تأليف وإنتاج الصوت عبر ${currentMusicModel}... (قد يستغرق دقيقة)`;

    try {
      const useHistory = isMultiTurnEdit && currentMusicModel === "lyria-4" && musicHistory.length > 0;
      const result = await callLyria({
        modelId: currentMusicModel,
        prompt: clean,
        preferWav: $("musicWavToggle").checked,
        instrumentalOnly: $("musicInstrumentalToggle").checked,
        refAudio: useHistory ? null : musicRefAudio,
        refImage: musicRefImage,
        history: useHistory ? musicHistory : [],
      });

      if (currentMusicModel === "lyria-4") {
        if (!useHistory) {
          musicHistory = [];
          musicTurnCount = 0;
        }
        musicHistory.push(result.userContent, result.modelContent);
        musicTurnCount += 1;
      }

      if (lastMusicTrack?.blobUrl) URL.revokeObjectURL(lastMusicTrack.blobUrl);
      const blob = new Blob([result.bytes], { type: result.mime });
      const blobUrl = URL.createObjectURL(blob);
      lastMusicTrack = {
        blobUrl,
        ext: result.ext,
        mime: result.mime,
        prompt: clean,
        lyrics: result.lyrics,
        modelId: currentMusicModel,
      };

      const player = $("musicAudioPlayer");
      player.src = blobUrl;
      player.classList.remove("hidden");

      $("musicResultMeta").textContent = `جاهز للاستماع 🎧 • ${currentMusicModel} • ${result.ext.toUpperCase()} • ${Math.round(result.bytes.length / 1024)} KB`;

      if (result.lyrics) {
        $("musicLyricsText").textContent = result.lyrics;
        $("musicLyricsText").classList.remove("hidden");
      }

      $("musicEditPanel").classList.toggle("hidden", currentMusicModel !== "lyria-4");
      if (isMultiTurnEdit) $("musicEditInput").value = "";
    } catch (err) {
      $("musicResultMeta").textContent = "تعذر إنتاج الموسيقى";
      $("musicLyricsText").textContent = err.message;
      $("musicLyricsText").classList.remove("hidden");
    } finally {
      isMusicBusy = false;
      $("musicGenerateBtn").disabled = false;
      $("musicApplyEditBtn").disabled = false;
    }
  };

  $("musicGenerateBtn").onclick = () => runMusicGeneration($("musicPromptInput").value, false);
  $("musicApplyEditBtn").onclick = () => runMusicGeneration($("musicEditInput").value, true);
  $("musicDownloadBtn").onclick = () => {
    if (!lastMusicTrack) return;
    const a = document.createElement("a");
    a.href = lastMusicTrack.blobUrl;
    a.download = `mulhim-music-${Date.now()}.${lastMusicTrack.ext}`;
    a.click();
  };
  $("musicSaveBtn").onclick = () => {
    if (!lastMusicTrack) return;
    addAsset({
      type: "MUSIC",
      platform: lastMusicTrack.modelId,
      title: `موسيقى: ${lastMusicTrack.prompt.slice(0, 34)}`,
      content: `النموذج: ${lastMusicTrack.modelId} (${lastMusicTrack.mime})\nالوصف: ${lastMusicTrack.prompt}${
        lastMusicTrack.lyrics ? `\n\nخطة اللحن / الكلمات:\n${lastMusicTrack.lyrics}` : ""
      }`,
    });
  };
  $("musicNewSessionBtn").onclick = () => {
    musicHistory = [];
    musicTurnCount = 0;
    if (lastMusicTrack?.blobUrl) URL.revokeObjectURL(lastMusicTrack.blobUrl);
    lastMusicTrack = null;
    $("musicAudioPlayer").pause();
    $("musicAudioPlayer").src = "";
    $("musicResultCard").classList.add("hidden");
  };

  // Multi-Model & Role-Based Chat
  document.querySelectorAll("#chatRoleRow .chip").forEach((chip) =>
    chip.addEventListener("click", () => {
      currentChatRole = chip.dataset.role;
      currentChatModel = CHAT_ROLES[currentChatRole].recommendedModel;
      renderChatHeaderAndStarters();
      showToast(`تم تفعيل دور «${CHAT_ROLES[currentChatRole].label}»`);
    })
  );
  document.querySelectorAll("#chatModelRow .chip").forEach((chip) =>
    chip.addEventListener("click", () => {
      currentChatModel = chip.dataset.model;
      renderChatHeaderAndStarters();
    })
  );

  $("chatFileInput").onchange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await readFileAsDataUrl(file);
      selectedChatImage = { base64: dataUrl.split(",")[1] || "", mime: file.type || "image/jpeg", dataUrl };
      $("chatImagePreview").src = dataUrl;
      $("chatImagePreviewWrap").classList.remove("hidden");
    } catch (err) {
      showToast(err.message);
    }
  };
  $("clearChatImageBtn").onclick = () => {
    selectedChatImage = null;
    $("chatFileInput").value = "";
    $("chatImagePreviewWrap").classList.add("hidden");
  };

  const sendChat = async (forcedText = null) => {
    if (isChatBusy) return;
    const q = (forcedText !== null ? forcedText : $("chatInput").value).trim();
    const imgToSend = forcedText !== null ? null : selectedChatImage;
    if (!q && !imgToSend) return;

    const promptText = q || "حلل هذه الصورة من منظور التسويق وبناء البراند.";
    const roleCfg = CHAT_ROLES[currentChatRole];
    const requestedModel = currentChatModel;

    if (forcedText === null) $("chatInput").value = "";
    if (imgToSend) {
      selectedChatImage = null;
      $("chatFileInput").value = "";
      $("chatImagePreviewWrap").classList.add("hidden");
    }

    appendChatBubble("user", promptText, { imageDataUrl: imgToSend?.dataUrl || null });
    const bot = appendChatBubble("model", "جارٍ التفكير...", {
      roleLabel: roleCfg.label,
      modelBadge: MODEL_META[requestedModel]?.shortLabel || requestedModel,
      showActions: false,
    });

    isChatBusy = true;
    $("chatSendBtn").disabled = true;
    try {
      const { text: reply, usedModel } = await callGemini({
        prompt: `[سياق البراند الحالي]:\n${brandPromptContext()}\n\n[الرسالة]:\n${promptText}`,
        model: requestedModel,
        systemText: roleCfg.system,
        imageBase64: imgToSend?.base64 || null,
        imageMime: imgToSend?.mime || "image/jpeg",
        history: chatHistory,
      });
      bot.body.textContent = reply;
      if (usedModel !== requestedModel && bot.badgesContainer) {
        const mb = bot.badgesContainer.querySelector(".mini-badge.teal");
        if (mb) mb.textContent = `${MODEL_META[usedModel]?.shortLabel || usedModel} (بديل)`;
      }
      bot.actions.classList.remove("hidden");
      chatHistory.push(
        { role: "user", parts: [{ text: promptText }] },
        { role: "model", parts: [{ text: reply }] }
      );
      $("chatMessages").scrollTop = $("chatMessages").scrollHeight;
    } catch (err) {
      bot.body.textContent = err.message;
    } finally {
      isChatBusy = false;
      $("chatSendBtn").disabled = false;
    }
  };

  $("chatSendBtn").onclick = () => sendChat();
  $("chatInput").addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      sendChat();
    }
  });
  $("clearChatBtn").onclick = () => {
    chatHistory = [];
    $("chatMessages").textContent = "";
    appendChatBubble(
      "model",
      `تم بدء جلسة جديدة بدور «${CHAT_ROLES[currentChatRole].label}» ونموذج ${MODEL_META[currentChatModel].shortLabel} ✨`,
      { roleLabel: CHAT_ROLES[currentChatRole].label, modelBadge: MODEL_META[currentChatModel].shortLabel }
    );
  };

  // Brand Builder & Library (Robust parsing + JSON import/export)
  $("aiBuildBrandBtn").onclick = async () => {
    const name = $("brandNameInput").value.trim();
    const industry = $("brandIndustryInput").value.trim();
    if (!name || !industry) return showToast("أدخل اسم البراند والمجال أولاً");
    $("aiBuildBrandBtn").disabled = true;
    try {
      const { text: raw } = await callGemini({
        prompt: `أنشئ هوية مختصرة لبراند "${name}" في مجال "${industry}" بلهجة "${$("brandDialectInput").value}". أجب بثلاثة أسطر فقط بدون تنسيق ماركداون:\nالشعار: ...\nالجمهور: ...\nالنبرة: ...`,
      });
      raw
        .replace(/[*_`#]/g, "")
        .split("\n")
        .forEach((line) => {
          const clean = line.trim();
          const colonIdx = clean.indexOf(":");
          if (colonIdx === -1) return;
          const val = clean.slice(colonIdx + 1).trim();
          if (clean.includes("الشعار")) $("brandSloganInput").value = val;
          else if (clean.includes("الجمهور")) $("brandAudienceInput").value = val;
          else if (clean.includes("النبرة")) $("brandToneInput").value = val;
        });
      showToast("تم اقتراح الهوية بالذكاء الاصطناعي ✨");
    } catch (err) {
      showToast(err.message);
    } finally {
      $("aiBuildBrandBtn").disabled = false;
    }
  };

  $("saveBrandBtn").onclick = () => {
    const name = $("brandNameInput").value.trim();
    const industry = $("brandIndustryInput").value.trim();
    if (!name || !industry) return showToast("اسم البراند والمجال مطلوبان");
    const next = getBrands().map((b) => ({ ...b, active: false }));
    next.unshift({
      id: `b_${Date.now()}`,
      name,
      industry,
      slogan: $("brandSloganInput").value.trim(),
      audience: $("brandAudienceInput").value.trim(),
      tone: $("brandToneInput").value.trim() || "فاخر وملهم",
      dialect: $("brandDialectInput").value,
      active: true,
    });
    saveJson(KEYS.brands, next);
    refreshHeaderStatus();
    renderBrands();
    showToast("تم حفظ البراند محلياً وتفعيله ✅");
  };

  $("librarySearchInput").oninput = renderAssets;

  $("exportLibraryBtn").onclick = () => {
    const blob = new Blob([JSON.stringify({ brands: getBrands(), assets: getAssets() }, null, 2)], {
      type: "application/json",
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "mulhim-library.json";
    a.click();
    URL.revokeObjectURL(url);
  };

  $("importLibraryInput").onchange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const parsed = JSON.parse(await file.text());
      if (Array.isArray(parsed.brands)) saveJson(KEYS.brands, parsed.brands);
      if (Array.isArray(parsed.assets)) saveJson(KEYS.assets, parsed.assets);
      refreshHeaderStatus();
      renderBrands();
      renderAssets();
      showToast("تم استيراد المكتبة بنجاح ✅");
    } catch {
      showToast("ملف JSON غير صالح");
    } finally {
      e.target.value = "";
    }
  };

  // Initial bootstrap
  currentChatModel = getValidModel();
  renderChatHeaderAndStarters();
  appendChatBubble(
    "model",
    "أهلاً بك في «مُلهِم» للويب ✨ أنت الآن في وضع الضيف بدون تسجيل دخول. اختر الدور والنموذج بالأعلى (Carbon للتفكير العميق، Neon للمهام المعقدة، Helium للعام، أو Flash للسرعة) وابدأ فوراً!",
    { roleLabel: CHAT_ROLES[currentChatRole].label, modelBadge: MODEL_META[currentChatModel].shortLabel }
  );
  updateMusicModelUi("lyria-4");
  refreshHeaderStatus();
  renderBrands();
  renderAssets();
})();
