# Document Manager - Android Application

A comprehensive Android application for managing, viewing, editing, and converting Word and PDF documents. The app provides an all-in-one solution for document operations without needing external applications.

## Features

### Document Management
- **Open & View**: Support for PDF and Microsoft Word (.docx) files
- **Edit Documents**: Edit Word documents directly in the app
- **File Operations**: Create, read, update, delete, rename documents
- **Search & Filter**: Quickly find documents by name or type
- **Organize**: Sort documents by type, date, and size

### Document Conversion
- **PDF to Word**: Convert PDF files to editable Word documents
- **Word to PDF**: Convert Word documents to PDF format
- **Batch Operations**: Convert multiple documents at once (future feature)

### File Support
- **PDF Files** (.pdf): Professional document format
- **Word Documents** (.docx, .doc): Microsoft Office documents
- **Expandable**: Framework supports adding more formats easily

### User Interface
- Material Design 3 interface
- Intuitive navigation
- Real-time search and filtering
- Document preview information
- Error handling and user feedback

## Technical Stack

### Core Libraries
- **Apache PDFBox 3.0.1**: PDF reading and manipulation
- **Apache POI 5.2.5**: Word document processing
- **iText 7 8.0.1**: Advanced PDF operations

### Android Framework
- **Kotlin**: Primary development language
- **MVVM Architecture**: Clean separation of concerns
- **Coroutines**: Asynchronous operations
- **StateFlow**: Reactive data management
- **Material Design Components**: Modern UI elements

### Build Configuration
- **Gradle Kotlin DSL**: Modern build system
- **minSdk**: 24 (Android 7.0)
- **targetSdk**: 36 (Android 14)
- **Compilation**: Java 11

## Project Structure

```
app/src/main/
├── java/com/krishna/document/
│   ├── MainActivity.kt              # Main app entry point
│   ├── DocumentViewerActivity.kt    # Document viewing/editing
│   ├── model/
│   │   └── DocumentFile.kt          # Data models
│   ├── data/
│   │   └── DocumentFileManager.kt   # File operations
│   ├── parser/
│   │   ├── DocumentHandler.kt       # Handler interface
│   │   ├── pdf/PDFHandler.kt        # PDF implementation
│   │   └── word/WordDocumentHandler.kt
│   ├── converter/
│   │   └── DocumentConverter.kt     # File conversion
│   ├── ui/
│   │   ├── adapters/
│   │   │   └── DocumentAdapter.kt   # RecyclerView adapter
│   │   └── viewmodels/
│   │       ├── MainViewModel.kt
│   │       └── DocumentViewerViewModel.kt
│   └── utils/
│       └── FileUtils.kt             # Utility functions
├── res/
│   ├── layout/
│   │   ├── activity_main.xml
│   │   ├── activity_document_viewer.xml
│   │   └── item_document.xml
│   ├── menu/
│   │   └── menu_viewer.xml
│   ├── values/
│   │   ├── colors.xml
│   │   ├── strings.xml
│   │   └── themes.xml
│   └── drawable/
└── AndroidManifest.xml
```

## Installation

### Prerequisites
- Android Studio Jellyfish or newer
- JDK 11+
- Android SDK 24+

### Build Steps

1. Clone or open the project in Android Studio
2. Sync Gradle files
3. Build the project:
   ```bash
   ./gradlew build
   ```
4. Run on emulator or device:
   ```bash
   ./gradlew installDebug
   ```

## Usage

### Opening Documents
1. Launch the app
2. Tap the **+** button to add documents
3. Select PDF or Word files from your device
4. Documents appear in the main list

### Viewing Documents
1. Tap any document in the list
2. Content displays in the viewer
3. Scroll to navigate document content
4. Tap menu (three dots) for options

### Editing Documents
1. Open a Word document
2. Tap menu → "Edit"
3. Modify the text as needed
4. Tap "Save" to save changes

### Converting Documents
1. Long-press a document (or use menu)
2. Select "Convert to [format]"
3. App creates converted file
4. New file appears in document list

### Search & Filter
- Use search bar to find documents by name
- Filter by type: All, PDF, or Word
- Results update in real-time

## Permissions

The app requires the following permissions:
- **READ_EXTERNAL_STORAGE**: Read document files
- **WRITE_EXTERNAL_STORAGE**: Save edited documents
- **MANAGE_EXTERNAL_STORAGE**: Access documents folder

For Android 13+, consider using MANAGE_EXTERNAL_STORAGE with appropriate scoped storage.

## Architecture & Design Patterns

### MVVM Architecture
- **Model**: DocumentFile, DocumentContent with business logic
- **View**: Activities, Fragments, Layouts
- **ViewModel**: MainViewModel, DocumentViewerViewModel managing UI state

### Design Patterns Used
- **Strategy Pattern**: DocumentHandler interface for different file types
- **Repository Pattern**: DocumentFileManager for data access
- **Factory Pattern**: Handler selection based on file type
- **Observer Pattern**: StateFlow for reactive updates

### Async Operations
- All I/O operations run on Dispatchers.IO
- UI updates on Main dispatcher
- Coroutines manage operation lifecycle

## Performance Considerations

### Memory Management
- Progressive text loading for large documents
- Lazy loading of pages
- Efficient file streaming

### File Handling
- Non-blocking I/O operations
- Proper resource cleanup
- Error recovery mechanisms

## Future Enhancements

1. **Advanced PDF Features**
   - Annotations and markups
   - Highlighting and underlining
   - Digital signatures

2. **Document Management**
   - Folder organization
   - Favorites/bookmarks
   - Document tagging

3. **Collaboration**
   - Document sharing
   - Cloud storage integration
   - Real-time collaboration

4. **Advanced Editing**
   - Rich text formatting
   - Image insertion
   - Table editing

5. **Performance**
   - Large file optimization
   - Caching mechanisms
   - Thumbnail generation

## Testing

### Unit Tests (To be implemented)
- DocumentHandler implementations
- FileUtils functions
- ViewModel logic

### Integration Tests (To be implemented)
- File operations workflow
- Document conversion
- UI interactions

## Known Limitations

1. **PDF Editing**: Direct editing not fully supported; uses annotations instead
2. **Complex Formatting**: Some advanced Word formatting may not be preserved during conversion
3. **Large Files**: Performance may degrade with very large documents (>100MB)
4. **Legacy Formats**: .doc (binary) format has limited support compared to .docx

## Troubleshooting

### File Not Opening
- Ensure file is in PDF or DOCX format
- Check file isn't corrupted
- Verify read permissions are granted

### Conversion Fails
- Check available storage space
- Ensure file format is supported
- Try with a smaller file first

### App Crashes
- Check Android version is 7.0+
- Clear app cache and data
- Reinstall application

## Contributing

To contribute to this project:
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

## License

This project is licensed under the MIT License - see LICENSE file for details.

## Support

For issues, feature requests, or questions:
- Create an issue in the repository
- Contact: krishna@example.com

## Acknowledgments

- Apache PDFBox team
- Apache POI team
- Material Design community
- Android development community

---

**Version**: 1.0.0
**Last Updated**: April 2026
**Minimum Android**: 7.0 (API 24)
**Target Android**: 14 (API 36)
