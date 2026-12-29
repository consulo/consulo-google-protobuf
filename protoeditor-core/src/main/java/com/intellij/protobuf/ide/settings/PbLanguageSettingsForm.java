/*
 * Copyright 2019 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.protobuf.ide.settings;

import com.intellij.protobuf.ide.settings.PbProjectSettings.ImportPathEntry;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserFactory;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.Table;
import consulo.ui.TableItemEditor;
import consulo.ui.TextAttribute;
import consulo.ui.TextBox;
import consulo.ui.TextBoxWithHistory;
import consulo.ui.ValueComponent;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.toolbar.AddAction;
import consulo.ui.ex.toolbar.EditAction;
import consulo.ui.ex.toolbar.ToolbarDecoratorBuilderFactory;
import consulo.ui.layout.DockLayout;
import consulo.ui.layout.LabeledLayout;
import consulo.ui.layout.LabeledLayoutStyle;
import consulo.ui.layout.VerticalLayout;
import consulo.ui.model.FlatDataModel;
import consulo.ui.model.MutableFlatDataModel;
import consulo.ui.style.ComponentColors;
import consulo.ui.util.LabeledBuilder;
import consulo.util.io.NioFiles;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.StandardFileSystems;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import google.protobuf.localize.ProtobufIdeLocalize;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * The protobuf language settings panel.
 */
class PbLanguageSettingsForm implements Supplier<Component> {
    // TODO(volkman): Add a help topic or something describing the various settings, and how path
    // order matters.

    private static final Pattern LEADING_TRAILING_SLASHES = Pattern.compile("(^/+)|(/+$)");

    private static final int LOCATION_COLUMN_WIDTH = 400;

    /**
     * A row of the table. Equal entries are different rows.
     */
    private static class ImportPath {
        private String myLocation = "";
        private String myPresentableLocation = "";
        private boolean myValid;
        private String myPrefix;

        private ImportPath(String location, String prefix) {
            setLocation(location);
            myPrefix = prefix;
        }

        private void setLocation(String location) {
            VirtualFile file = VirtualFileManager.getInstance().findFileByUrl(location);
            myLocation = location;
            myPresentableLocation = file != null ? file.getPresentableUrl() : location;
            myValid = file != null && file.isDirectory();
        }

        private ImportPathEntry toEntry() {
            return new ImportPathEntry(myLocation, myPrefix);
        }
    }

    private final Project myProject;
    private final PbProjectSettings mySettings;

    private final CheckBox myAutoConfigBox;
    private final MutableFlatDataModel<ImportPath> myImportPaths = FlatDataModel.of(List.of());
    private final Table<ImportPath> myImportPathTable;
    private final TextBoxWithHistory myDescriptorPathBox;
    private final Label myDescriptorProblemLabel;
    private final Component myLayout;

    @RequiredUIAccess
    PbLanguageSettingsForm(Project project, PbProjectSettings settings) {
        myProject = project;
        mySettings = settings;

        myAutoConfigBox = CheckBox.create(ProtobufIdeLocalize.settingsLanguageAutoconfig());
        myImportPathTable = Table.create(myImportPaths);
        myDescriptorPathBox = TextBoxWithHistory.create();
        myDescriptorProblemLabel = Label.create(ProtobufIdeLocalize.settingsLanguageDescriptorPathNotFound());

        // loadSettings() sets the value without an event, so it does not start the automatic configuration again
        myAutoConfigBox.addValueListener(event -> {
            if (isAutoConfigEnabled()) {
                applyAutomaticConfiguration();
            }
            else {
                updateEnabled();
                rebuildImportPathRows();
            }
        });

        myLayout = DockLayout.create()
            .top(myAutoConfigBox)
            .center(LabeledLayout.create(
                ProtobufIdeLocalize.settingsLanguageImportPaths(),
                createImportPathsPanel(),
                LabeledLayoutStyle.NO_INDENT
            ))
            .bottom(createDescriptorPathPanel());
    }

    @Override
    public Component get() {
        return myLayout;
    }

    @RequiredUIAccess
    void reset() {
        loadSettings(mySettings);
    }

    @RequiredUIAccess
    boolean isModified() {
        return !(getImportPathEntries().equals(mySettings.getImportPathEntries())
            && getDescriptorPath().equals(mySettings.getDescriptorPath())
            && isAutoConfigEnabled() == mySettings.isAutoConfigEnabled());
    }

    @RequiredUIAccess
    void apply() {
        myImportPathTable.stopEditing();
        applyNoNotify(mySettings);
        PbProjectSettings.notifyUpdated(myProject);
    }

    @RequiredUIAccess
    private void loadSettings(PbProjectSettings settings) {
        myAutoConfigBox.setValue(settings.isAutoConfigEnabled(), false);
        myDescriptorPathBox.setValue(settings.getDescriptorPath(), false);

        List<ImportPath> paths = new ArrayList<>();
        for (ImportPathEntry entry : settings.getImportPathEntries()) {
            paths.add(new ImportPath(entry.getLocation(), entry.getPrefix()));
        }
        myImportPaths.replaceAll(paths);

        updateEnabled();
        updateDescriptorProblem();
    }

    private void applyNoNotify(PbProjectSettings settings) {
        settings.setAutoConfigEnabled(isAutoConfigEnabled());
        settings.setDescriptorPath(getDescriptorPath());
        settings.setImportPathEntries(getImportPathEntries());
    }

    @RequiredUIAccess
    private Component createDescriptorPathPanel() {
        myDescriptorPathBox.setHistory(
            List.copyOf(ProjectSettingsConfiguratorManager.getInstance(myProject).getDescriptorPathSuggestions())
        );
        myDescriptorPathBox.addValueListener(event -> updateDescriptorProblem());

        myDescriptorProblemLabel.setForegroundColor(ComponentColors.ERROR_FOREGROUND);
        myDescriptorProblemLabel.setVisible(false);

        return VerticalLayout.create()
            .add(LabeledBuilder.filled(ProtobufIdeLocalize.settingsLanguageDescriptorPath(), myDescriptorPathBox))
            .add(myDescriptorProblemLabel);
    }

    @RequiredUIAccess
    private Component createImportPathsPanel() {
        myImportPaths.addListener(event -> updateDescriptorProblem());

        myImportPathTable.setAllowMultipleSelect(true);
        myImportPathTable.addColumn(ProtobufIdeLocalize.location(), (ImportPath path) -> path.myLocation)
            .setWidth(LOCATION_COLUMN_WIDTH)
            .setRenderer((presentation, value, path) -> {
                presentation.withIcon(path.myValid ? PlatformIconGroup.nodesFolder() : PlatformIconGroup.generalError());
                presentation.append(path.myPresentableLocation, path.myValid ? TextAttribute.REGULAR : TextAttribute.ERROR);
            })
            .setEditor(new LocationEditor());
        myImportPathTable.addColumn(ProtobufIdeLocalize.prefix(), (ImportPath path) -> path.myPrefix)
            .setEditor(new PrefixEditor());

        return ToolbarDecoratorBuilderFactory.getInstance()
            .create(myImportPathTable)
            .addOrReplaceAction(new AddAction<ImportPath>() {
                @Override
                @RequiredUIAccess
                protected void doAdd(AnActionEvent e) {
                    chooseLocation("", location -> addImportPath(new ImportPath(location, "")));
                }
            })
            .addOrReplaceAction(new EditAction<ImportPath>() {
                @Override
                @RequiredUIAccess
                protected void doEdit(ImportPath path, AnActionEvent e) {
                    myImportPathTable.stopEditing();
                    chooseLocation(path.myLocation, location -> {
                        path.setLocation(location);
                        myImportPaths.update(path);
                    });
                }
            })
            .build();
    }

    @RequiredUIAccess
    private void addImportPath(ImportPath path) {
        myImportPaths.add(path);
        myImportPathTable.deselectAll();
        myImportPathTable.select(path);
        myImportPathTable.scrollTo(path);
    }

    /**
     * Asks for a folder, or for a folder of an archive.
     */
    @RequiredUIAccess
    private void chooseLocation(String location, @RequiredUIAccess Consumer<String> consumer) {
        FileChooserDescriptor descriptor = new FileChooserDescriptor(
            false, // chooseFiles
            true, // chooseFolders
            false, // chooseJars
            false, // chooseJarsAsFiles
            true, // chooseJarContents
            false // chooseMultiple
        ).withShowFileSystemRoots(true).withShowHiddenFiles(true);

        // a local url is preselected without the virtual file system
        Path initialPath = location.startsWith(StandardFileSystems.FILE_PROTOCOL_PREFIX)
            ? NioFiles.toPath(VirtualFileUtil.urlToPath(location))
            : null;

        FileChooserFactory.getInstance()
            .newBuilder(descriptor)
            .project(myProject)
            .toSelect(initialPath)
            .showSingleAsVirtualFile()
            .whenComplete((file, error) -> {
                if (error == null && file != null) {
                    consumer.accept(file.getUrl());
                }
            });
    }

    private List<ImportPathEntry> getImportPathEntries() {
        List<ImportPathEntry> entries = new ArrayList<>();
        for (ImportPath path : myImportPaths) {
            entries.add(path.toEntry());
        }
        return entries;
    }

    private String getDescriptorPath() {
        return StringUtil.notNullize(myDescriptorPathBox.getValue());
    }

    private boolean isAutoConfigEnabled() {
        return Boolean.TRUE.equals(myAutoConfigBox.getValue());
    }

    @RequiredUIAccess
    private void updateEnabled() {
        boolean manual = !isAutoConfigEnabled();
        myImportPathTable.setEnabled(manual);
        myDescriptorPathBox.setEnabled(manual);
    }

    /**
     * Whether a cell can be edited is asked when its row is built, so the rows are built again after it was changed.
     */
    @RequiredUIAccess
    private void rebuildImportPathRows() {
        List<ImportPath> paths = new ArrayList<>();
        for (ImportPath path : myImportPaths) {
            paths.add(path);
        }
        myImportPaths.replaceAll(paths);
    }

    private boolean isDescriptorPathValid() {
        PbProjectSettings tempSettings = new PbProjectSettings();
        applyNoNotify(tempSettings);
        return new SettingsFileResolveProvider(tempSettings).getDescriptorFile(myProject) != null;
    }

    @RequiredUIAccess
    private void updateDescriptorProblem() {
        myDescriptorProblemLabel.setVisible(!getDescriptorPath().isEmpty() && !isDescriptorPathValid());
    }

    @RequiredUIAccess
    private void applyAutomaticConfiguration() {
        myImportPathTable.stopEditing();

        PbProjectSettings currentSettings = mySettings.copy();
        applyNoNotify(currentSettings);
        PbProjectSettings newSettings =
            ProjectSettingsConfiguratorManager.getInstance(myProject).configure(currentSettings.copy());
        loadSettings(newSettings != null ? newSettings : currentSettings);
    }

    private abstract class PathEditor implements TableItemEditor<ImportPath, String> {
        @Override
        public boolean isEditable(ImportPath path) {
            return !isAutoConfigEnabled();
        }
    }

    private class LocationEditor extends PathEditor {
        @Override
        @RequiredUIAccess
        public ValueComponent<String> createComponent(ImportPath path) {
            return TextBox.create(path.myLocation);
        }

        @Override
        @RequiredUIAccess
        public void commit(ImportPath path, @Nullable String value) {
            path.setLocation(StringUtil.notNullize(value).trim());
            updateDescriptorProblem();
        }
    }

    private class PrefixEditor extends PathEditor {
        @Override
        @RequiredUIAccess
        public ValueComponent<String> createComponent(ImportPath path) {
            return TextBox.create(path.myPrefix);
        }

        @Override
        @RequiredUIAccess
        public void commit(ImportPath path, @Nullable String value) {
            // Remove leading and trailing slashes, duplicate slashes, and leading and trailing spaces.
            path.myPrefix = LEADING_TRAILING_SLASHES.matcher(StringUtil.notNullize(value).trim()).replaceAll("");
            updateDescriptorProblem();
        }
    }
}
