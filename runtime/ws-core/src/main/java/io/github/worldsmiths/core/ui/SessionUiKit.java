package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Input;

/** Package seam so pointer polling reaches the session without branching on Fake vs Default. */
abstract class SessionUiKit implements UiKit {
  UiSession session;

  @Override
  public UiHit update(Input input, Actions actions) {
    return session.update(input, actions);
  }

  @Override
  public UiNode find(String id) {
    if (id == null || id.isEmpty()) {
      return null;
    }
    return session.findById(id);
  }

  @Override
  public Button findButton(String id) {
    return typed(id, Button.class);
  }

  @Override
  public Toggle findToggle(String id) {
    return typed(id, Toggle.class);
  }

  @Override
  public Label findLabel(String id) {
    return typed(id, Label.class);
  }

  @Override
  public Slider findSlider(String id) {
    return typed(id, Slider.class);
  }

  @Override
  public CheckBox findCheckBox(String id) {
    return typed(id, CheckBox.class);
  }

  @Override
  public Dropdown findDropdown(String id) {
    return typed(id, Dropdown.class);
  }

  @Override
  public Panel findPanel(String id) {
    return typed(id, Panel.class);
  }

  @Override
  public VBox findVBox(String id) {
    return typed(id, VBox.class);
  }

  @Override
  public HBox findHBox(String id) {
    return typed(id, HBox.class);
  }

  @Override
  public Grid findGrid(String id) {
    return typed(id, Grid.class);
  }

  @Override
  public ModalOverlay findModal(String id) {
    return typed(id, ModalOverlay.class);
  }

  @Override
  public Image findImage(String id) {
    return typed(id, Image.class);
  }

  @Override
  public ColorRect findColorRect(String id) {
    return typed(id, ColorRect.class);
  }

  @Override
  public ProgressBar findProgress(String id) {
    return typed(id, ProgressBar.class);
  }

  @Override
  public TextField findTextField(String id) {
    return typed(id, TextField.class);
  }

  @Override
  public RadioGroup findRadioGroup(String id) {
    return typed(id, RadioGroup.class);
  }

  @Override
  public Radio findRadio(String id) {
    return typed(id, Radio.class);
  }

  @Override
  public Scroll findScroll(String id) {
    return typed(id, Scroll.class);
  }

  @Override
  public List findList(String id) {
    return typed(id, List.class);
  }

  @Override
  public Tabs findTabs(String id) {
    return typed(id, Tabs.class);
  }

  @Override
  public Spacer findSpacer(String id) {
    return typed(id, Spacer.class);
  }

  private <T> T typed(String id, Class<T> type) {
    UiNode node = find(id);
    return type.isInstance(node) ? type.cast(node) : null;
  }
}
