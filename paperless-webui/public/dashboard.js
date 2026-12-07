import { api } from "./api.js";

const documentList = document.querySelector("#document-list");
const documentCount = document.querySelector("#document-count");
const categoryCount = document.querySelector("#category-count");
const categorySelect = document.querySelector("#categoryId");
const message = document.querySelector("#page-message");
const documentForm = document.querySelector("#document-form");
const categoryForm = document.querySelector("#category-form");
const searchForm = document.querySelector("#search-form");
const searchReset = document.querySelector("#search-reset");
const documentListTitle = document.querySelector("#document-list-title");
const MAX_FILE_SIZE = 10 * 1024 * 1024; // must match spring.servlet.multipart.max-file-size

function showMessage(text, type = "success") {
    message.textContent = text;
    message.className = `alert ${type === "error" ? "alert-danger" : "alert-success"}`;
}

function clearMessage() {
    message.className = "alert d-none";
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function renderDocuments(documents, emptyText = "Noch keine Dokumente vorhanden.") {
    if (documents.length === 0) {
        documentList.innerHTML = `<p class="text-body-secondary p-3 mb-0">${escapeHtml(emptyText)}</p>`;
        return;
    }

    documentList.innerHTML = documents.map((document) => `
        <a class="list-group-item list-group-item-action d-flex align-items-center gap-3 py-3"
           href="document.html?id=${document.id}">
            <span class="file-icon rounded bg-primary-subtle text-primary fw-bold d-flex align-items-center justify-content-center">
                ${document.contentType === "application/pdf" ? "PDF" : "FILE"}
            </span>
            <span class="flex-grow-1 text-truncate">
                <strong class="d-block text-truncate">${escapeHtml(document.title)}</strong>
                <small class="text-body-secondary">${escapeHtml(document.fileName)}</small>
            </span>
            <span class="badge rounded-pill text-bg-light border">${escapeHtml(document.categoryName || "Ohne Kategorie")}</span>
            <span class="text-body-secondary" aria-hidden="true">›</span>
        </a>
    `).join("");
}

function renderCategories(categories) {
    categoryCount.textContent = categories.length;
    categorySelect.innerHTML = '<option value="">Keine Kategorie</option>' + categories
        .map((category) => `<option value="${category.id}">${escapeHtml(category.name)}</option>`)
        .join("");
}

async function loadDashboard() {
    clearMessage();
    try {
        const [documents, categories] = await Promise.all([
            api.getDocuments(),
            api.getCategories()
        ]);
        documentCount.textContent = documents.length;
        renderDocuments(documents);
        renderCategories(categories);
        showSearchMode(null);
    } catch (error) {
        showMessage(`Daten konnten nicht geladen werden: ${error.message}`, "error");
        documentList.innerHTML = '<p class="text-body-secondary p-3 mb-0">Keine Verbindung zum Server.</p>';
    }
}

// Shows the message under the field and marks the field red (Bootstrap "is-invalid").
function setFieldError(fieldId, text) {
    document.querySelector(`#${fieldId}-error`).textContent = text;
    document.querySelector(`#${fieldId}`).classList.toggle("is-invalid", Boolean(text));
}

function validateDocument(title, file) {
    let valid = true;
    setFieldError("title", "");
    setFieldError("file", "");

    if (!title.trim()) {
        setFieldError("title", "Bitte einen Titel eingeben.");
        valid = false;
    }

    if (!file || file.size === 0) {
        setFieldError("file", "Bitte eine PDF-Datei auswählen.");
        valid = false;
    } else if (!file.name.toLowerCase().endsWith(".pdf")) {
        setFieldError("file", "Nur PDF-Dateien sind erlaubt.");
        valid = false;
    } else if (file.size > MAX_FILE_SIZE) {
        setFieldError("file", "Die Datei ist zu groß (max. 10 MB).");
        valid = false;
    }

    return valid;
}

documentForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formData = new FormData(documentForm);
    const title = formData.get("title");
    const file = formData.get("file");

    if (!validateDocument(title, file)) {
        showMessage("Bitte die markierten Eingaben korrigieren.", "error");
        return;
    }

    if (!formData.get("categoryId")) {
        formData.delete("categoryId");
    }

    try {
        await api.uploadDocument(formData);
        documentForm.reset();
        await loadDashboard();
        showMessage("Dokument wurde hochgeladen.");
    } catch (error) {
        showMessage(`Dokument konnte nicht hochgeladen werden: ${error.message}`, "error");
    }
});

categoryForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const name = new FormData(categoryForm).get("name").trim();
    setFieldError("categoryName", "");

    if (!name) {
        setFieldError("categoryName", "Bitte einen Kategorienamen eingeben.");
        showMessage("Bitte die markierte Eingabe korrigieren.", "error");
        return;
    }

    try {
        await api.createCategory({ name });
        categoryForm.reset();
        await loadDashboard();
        showMessage("Kategorie wurde gespeichert.");
    } catch (error) {
        showMessage(`Kategorie konnte nicht gespeichert werden: ${error.message}`, "error");
    }
});

// Switches the list heading between "all documents" and the results of a search.
function showSearchMode(query) {
    documentListTitle.textContent = query ? `Suchergebnisse für „${query}“` : "Dokumente";
    searchReset.classList.toggle("d-none", !query);
}

searchForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const query = new FormData(searchForm).get("q").trim();
    setFieldError("search-query", "");

    if (!query) {
        setFieldError("search-query", "Bitte einen Suchbegriff eingeben.");
        return;
    }

    clearMessage();
    try {
        const results = await api.searchDocuments(query);
        renderDocuments(results, "Keine Dokumente gefunden.");
        showSearchMode(query);
    } catch (error) {
        showMessage(`Suche fehlgeschlagen: ${error.message}`, "error");
    }
});

searchReset.addEventListener("click", () => {
    searchForm.reset();
    setFieldError("search-query", "");
    loadDashboard();
});

document.querySelector("#refresh-button").addEventListener("click", loadDashboard);
loadDashboard();
