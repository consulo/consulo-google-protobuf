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
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;
import google.protobuf.localize.ProtobufIdeLocalize;
import jakarta.inject.Inject;
import jakarta.inject.Provider;
import org.jspecify.annotations.Nullable;

/**
 * A {@link Configurable} that provides a protobuf text format language settings panel.
 */
@ExtensionImpl
public class PbTextLanguageSettingsConfigurable extends SimpleConfigurableByProperties implements ProjectConfigurable {
    private static final String ID = "google.prototext.language";

    private final Provider<PbTextLanguageSettings> mySettings;

    @Inject
    public PbTextLanguageSettingsConfigurable(Provider<PbTextLanguageSettings> settings) {
        mySettings = settings;
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public @Nullable String getParentId() {
        return PbLanguageSettingsConfigurable.ID;
    }

    @Override
    public LocalizeValue getDisplayName() {
        return ProtobufIdeLocalize.prototextSettingsProjectDisplay();
    }

    @Override
    @RequiredUIAccess
    protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
        PbTextLanguageSettings settings = mySettings.get();

        CheckBox missingSchemaWarningBox = CheckBox.create(ProtobufIdeLocalize.prototextSettingsMissingSchema());
        propertyBuilder.add(
            missingSchemaWarningBox,
            settings::isMissingSchemaWarningEnabled,
            settings::setMissingSchemaWarningEnabled
        );

        return VerticalLayout.create().add(missingSchemaWarningBox);
    }
}
