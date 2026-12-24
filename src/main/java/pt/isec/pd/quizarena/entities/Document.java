package pt.isec.pd.quizarena.entities;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String storagePath;

    @Column(nullable = false)
    private long sizeBytes;

    private Integer pageCount;

    @ManyToOne(optional = false)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    private User uploadedBy;

    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne
    @JoinColumn(name = "room_id")
    private Room room; // Null if uploaded directly to the public repository

    @Column(nullable = false)
    private String scope; // ROOM or PUBLIC

    @Column(nullable = false)
    private String textStatus = "PROCESSING"; // PROCESSING, READY, FAILED

    @Column(columnDefinition = "TEXT")
    private String extractedText;

    @Column(nullable = false)
    private boolean deleted = false;

    @Column(nullable = false)
    private Instant createdAt;

    public Document() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }

    public Integer getPageCount() { return pageCount; }
    public void setPageCount(Integer pageCount) { this.pageCount = pageCount; }

    public User getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(User uploadedBy) { this.uploadedBy = uploadedBy; }

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    public String getTextStatus() { return textStatus; }
    public void setTextStatus(String textStatus) { this.textStatus = textStatus; }

    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }

    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}