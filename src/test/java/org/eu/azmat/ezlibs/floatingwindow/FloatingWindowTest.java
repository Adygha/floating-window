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
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Polygon;
import javafx.stage.Stage;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import static org.testfx.assertions.api.Assertions.assertThat;

import java.net.URL;
import java.util.MissingResourceException;

@ExtendWith(ApplicationExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FloatingWindowTest {
    private static final String RED_CSS_RESOURCE = "red-floating-window.css";
//    private static final String SHOW_BUTTON_ID = "showFloatingWindowButton";
    private static final double BOARDER_THICKNESS = 1.0;
    private static final double DEF_BORDER_WIDTH = 4.0;
    private static final double DEF_GRIP_WIDTH = 30.0;
    private Button button;
    private FloatingWindow floatingWindow;

    @Start
    private void start(Stage stage) {
        this.button = new Button("Show Floating Window");
        floatingWindow = new FloatingWindow();

//        this.button.setId(FloatingWindowTest.SHOW_BUTTON_ID);
        this.button.setOnAction(_ -> floatingWindow.showAt(
            this.button, 400.0, 220.0, this.button, 20.0, -40.0, this.button, Side.TOP));
        stage.setAlwaysOnTop(true);
        stage.setScene(new Scene(new StackPane(this.button), 300.0, 200.0));
        stage.show();
    }

    // Helper private window (helps in code refactoring)
    private void assertFloatingWindowColor(Paint color) {
        assertThat(floatingWindow.getArrowPolygon().getFill()).isEqualTo(color);
        assertThat(floatingWindow.getMainPane().getBackground().getFills().getFirst().getFill()).isEqualTo(color);
    }

    @Test
    @Order(1)
    void floatingWindow_ByDefault_ShouldHaveExpectedComponentsAndShouldNotShow() {
        assertThat(floatingWindow.getRoot()).isInstanceOf(Parent.class); // Got this from Scene (only assume as Parent)
        assertThat(floatingWindow.getRoot().getChildrenUnmodifiable().size()).isEqualTo(2);
        assertThat(floatingWindow.getMainPane()).isExactlyInstanceOf(AnchorPane.class);
        assertThat(floatingWindow.getArrowPolygon()).isExactlyInstanceOf(Polygon.class);
        assertThat(floatingWindow).isNotShowing();
    }

    @Test
    @Order(2)
    void floatingWindow_WhenAfterClickToShow_ShouldShowWithDefaultColor(FxRobot robot) {
        robot.clickOn(this.button);
        assertThat(floatingWindow).isShowing();
        this.assertFloatingWindowColor(Color.SKYBLUE);
    }

    @Test
    @Order(3)
    void floatingWindow_WhenChangingStyleSheet_ShouldShowWithNewColor(FxRobot robot) {
        final URL cssFile = this.getClass().getResource(FloatingWindowTest.RED_CSS_RESOURCE);

        if (cssFile == null) {
            throw new MissingResourceException("Missing '" + FloatingWindowTest.RED_CSS_RESOURCE + "' resource.",
                this.getClass().getName(), FloatingWindowTest.RED_CSS_RESOURCE);
        }
        robot.clickOn(this.button);
        assertThat(floatingWindow).isShowing();
        robot.interact(() -> {
            floatingWindow.getRoot().getStylesheets().add(cssFile.toExternalForm());
            WaitForAsyncUtils.waitForFxEvents();
            floatingWindow.getRoot().applyCss();
            floatingWindow.getRoot().layout();
        });
        this.assertFloatingWindowColor(Color.RED);
    }

    @Test
    @Order(4)
    void setGetBoarderWidth_WhenDefaultBoarderWidthChanges_ShouldReflectOnGUI(FxRobot robot) {
        final TextArea textArea = new TextArea("Some Content Text");
        final double newBoarderWidth = 10.0;

        assertThat(floatingWindow.getBoarderWidth()).isEqualTo(FloatingWindowTest.DEF_BORDER_WIDTH);
        robot.interact(() -> {
            floatingWindow.setBoarderWidth(newBoarderWidth);
            floatingWindow.setContent(textArea);
        });
        robot.clickOn(this.button);
        assertThat(floatingWindow.getBoarderWidth()).isEqualTo(newBoarderWidth);
        // Next, check left border width
        assertThat(textArea.getLayoutX()).isEqualTo(FloatingWindowTest.BOARDER_THICKNESS + newBoarderWidth);
        // Next, check right border width
        assertThat(textArea.getWidth()).isEqualTo(
            floatingWindow.getMainPane().getWidth()
                - (FloatingWindowTest.BOARDER_THICKNESS * 2.0)
                - (newBoarderWidth * 2.0)
        );
        // Next, check bottom border width
        assertThat(textArea.getHeight()).isEqualTo(
            floatingWindow.getMainPane().getHeight()
                - (FloatingWindowTest.BOARDER_THICKNESS * 2.0)
                - FloatingWindowTest.DEF_GRIP_WIDTH
                - newBoarderWidth
        );
    }

    @Test
    @Order(5)
    void setGetGripWidth_WhenDefaultGripHeightChanges_ShouldReflectOnGUI(FxRobot robot) {
        final TextArea textArea = new TextArea("Some Content Text");
        final double newGripHeight = 50.0;

        assertThat(floatingWindow.getGripHeight()).isEqualTo(FloatingWindowTest.DEF_GRIP_WIDTH);
        robot.interact(() -> {
            floatingWindow.setGripHeight(newGripHeight);
            floatingWindow.setContent(textArea);
        });
        robot.clickOn(this.button);
        assertThat(floatingWindow.getGripHeight()).isEqualTo(newGripHeight);
        // Next, check top grip height
        assertThat(textArea.getLayoutY()).isEqualTo(FloatingWindowTest.BOARDER_THICKNESS + newGripHeight);
    }

    @Test
    @Order(6)
    void setGetClearContent_WhenSettingNewContent_NewContentShouldReplaceOldOne(FxRobot robot) {
        final TextArea textArea1 = new TextArea("First Content");
        final TextArea textArea2 = new TextArea("Second Content");

        robot.clickOn(this.button);
        assertThat(floatingWindow.getContent()).isNull();
        assertThat(floatingWindow.getMainPane().getChildren().size()).isZero();
        robot.interact(() -> floatingWindow.setContent(textArea1));
        assertThat(floatingWindow.getContent()).isSameAs(textArea1);
        assertThat(floatingWindow.getMainPane().getChildren().size()).isOne();
        robot.interact(() -> floatingWindow.setContent(textArea2));
        assertThat(floatingWindow.getContent()).isSameAs(textArea2);
        assertThat(floatingWindow.getMainPane().getChildren().size()).isOne();
        robot.interact(() -> floatingWindow.clearContent());
        assertThat(floatingWindow.getContent()).isNull();
        assertThat(floatingWindow.getMainPane().getChildren().size()).isZero();
    }
}
