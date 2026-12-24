package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import jakarta.annotation.PreDestroy;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import pt.isec.pd.quizarena.entities.Document;
import pt.isec.pd.quizarena.repositories.DocumentRepository;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Extracts the text of uploaded documents in background threads,
// so the upload request returns immediately with textStatus = PROCESSING.
@Service
public class TextExtractionService {

    private final DocumentRepository documentRepository;

    // Pool with 2 worker threads (same idea as the thread pools in PD-4)
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    @Autowired
    public TextExtractionService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    // Called after the document is saved; the work runs later in another thread
    public void extractLater(String documentId) {
        executor.execute(() -> extract(documentId)); // same as pool.execute(()->{...}) in PD-4
    }

    private void extract(String documentId) {
        Document doc = documentRepository.findById(documentId).orElse(null);
        if (doc == null) {
            return;
        }

        try {
            Path path = Path.of(doc.getStoragePath());

            if (doc.getFileName().toLowerCase().endsWith(".pdf")) {
                try (PDDocument pdf = Loader.loadPDF(new File(path.toString()))) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    doc.setPageCount(pdf.getNumberOfPages());
                    doc.setExtractedText(stripper.getText(pdf));
                }
            } else {
                doc.setExtractedText(Files.readString(path, StandardCharsets.UTF_8));
            }
            doc.setTextStatus("READY");
        } catch (Exception e) {
            doc.setTextStatus("FAILED");
        }

        documentRepository.save(doc);
    }

    // Stops the threads when the server shuts down
    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }
}
