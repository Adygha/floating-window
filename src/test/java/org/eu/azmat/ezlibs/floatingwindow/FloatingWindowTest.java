/*********************************************************************************
 * Copyright © 2026 Janty Azmat. All Rights Reserved.
 * --
 * DISCLAIMER:
 * THIS DISCLAIMER IS NOT A LICENSE AND DOES NOT GRANT ANY RIGHTS OR PERMISSIONS.
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS “AS IS”
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 ********************************************************************************/

package org.eu.azmat.ezlibs.floatingwindow;

import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.assertions.api.Assertions;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

@ExtendWith(ApplicationExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FloatingWindowTest {
    private static final String SHOW_BUTTON_ID = "showFloatingWindowButton";
    private FloatingWindow floatingWindow;

    @Start
    private void start(Stage stage) {
        Button button = new Button("Show Floating Window");
        floatingWindow = new FloatingWindow();
        button.setId(FloatingWindowTest.SHOW_BUTTON_ID);
        button.setOnAction(_ -> floatingWindow.showAt(button, 400.0, 220.0, button, 20.0, -40.0, button, Side.TOP));
        stage.setAlwaysOnTop(true);
        stage.setScene(new Scene(new StackPane(button), 300.0, 200.0));
        stage.show();
    }

    @Test
    @Order(1)
    void floatingWindow_ByDefault_ShouldNotShow() {
//        FxAssert.verifyThat(floatingWindow, WindowMatchers.isNotShowing());
        Assertions.assertThat(floatingWindow).isNotShowing();
    }

    @Test
    @Order(2)
    void floatingWindow_ByAfterClick_ShouldShow(FxRobot robot) {
        robot.clickOn('#' + FloatingWindowTest.SHOW_BUTTON_ID);
//        FxAssert.verifyThat(floatingWindow, WindowMatchers.isShowing());
        Assertions.assertThat(floatingWindow).isShowing();
    }
}
