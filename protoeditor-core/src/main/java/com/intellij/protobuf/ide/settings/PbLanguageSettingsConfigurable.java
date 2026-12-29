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

import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.Configurable;
import consulo.configurable.ProjectConfigurable;
import consulo.configurable.SimpleConfigurable;
import consulo.configurable.StandardConfigurableIds;
import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import google.protobuf.localize.ProtobufIdeLocalize;
import jakarta.inject.Inject;
import jakarta.inject.Provider;
import org.jspecify.annotations.Nullable;

/**
 * A {@link Configurable} that provides a protobuf language settings panel.
 */
@ExtensionImpl
public class PbLanguageSettingsConfigurable extends SimpleConfigurable<PbLanguageSettingsForm>
    implements ProjectConfigurable, Configurable.NoScroll {

    public static final String ID = "proto";

    private final Project myProject;
    private final Provider<PbProjectSettings> mySettings;

    @Inject
    public PbLanguageSettingsConfigurable(Project project, Provider<PbProjectSettings> settings) {
        myProject = project;
        mySettings = settings;
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public @Nullable String getParentId() {
        return StandardConfigurableIds.EDITOR_GROUP;
    }

    @Override
    public LocalizeValue getDisplayName() {
        return ProtobufIdeLocalize.settingsProjectDisplay();
    }

    @Override
    @RequiredUIAccess
    protected PbLanguageSettingsForm createPanel(Disposable uiDisposable) {
        return new PbLanguageSettingsForm(myProject, mySettings.get());
    }

    @Override
    @RequiredUIAccess
    protected boolean isModified(PbLanguageSettingsForm form) {
        return form.isModified();
    }

    @Override
    @RequiredUIAccess
    protected void apply(PbLanguageSettingsForm form) {
        form.apply();
    }

    @Override
    @RequiredUIAccess
    protected void reset(PbLanguageSettingsForm form) {
        form.reset();
    }
}
