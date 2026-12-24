/*********************************************************************************
 * Copyright © 2026 Janty Azmat. All Rights Reserved.
 * -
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

import javafx.event.Event;
import javafx.event.EventDispatchChain;
import javafx.event.EventDispatcher;
import javafx.geometry.*;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Polygon;
import javafx.stage.PopupWindow;
import javafx.stage.Screen;

import java.net.URL;
import java.util.Deque;
import java.util.LinkedList;
import java.util.MissingResourceException;

/**
 * A class that represents a floating window that has an indication arrow, and can be dismissed using Esc or by pressing
 * or clicking outside it.
 */
public class FloatingWindow extends PopupWindow {

    /**
     * Used to initiate a node's EventDispatchChain.
     * Since 'com.sun.javafx.event.EventDispatchChainImpl.java' is the only provided implementation of
     * EventDispatchChain (which needs dealing with extra JVM args), this:
     * <a href="https://stackoverflow.com/questions/49538364">https://stackoverflow.com/questions/49538364</a>
     * simpler solution seemed better.
     */
    private static class SimpleChain implements EventDispatchChain {
        private final Deque<EventDispatcher> dispatchers = new LinkedList<>();

        @Override
        public EventDispatchChain append(EventDispatcher eventDispatcher) {
            this.dispatchers.addLast(eventDispatcher);
            return this;
        }

        @Override
        public EventDispatchChain prepend(EventDispatcher eventDispatcher) {
            this.dispatchers.addFirst(eventDispatcher);
            return this;
        }

        @Override
        public Event dispatchEvent(Event event) {
            if (this.dispatchers.peekFirst() == null) {
                return event;
            } else {
                Event outEvent = this.dispatchers.removeFirst().dispatchEvent(event, this);
                if (outEvent == null) {
                    event.consume();
                    return event;
                } else {
                    return outEvent;
                }
            }
        }
    }

    private static final String CSS_RESOURCE = "floating-window.css";
    private static final double DEF_BORDER_WIDTH = 4.0; // The default width of the window borders
    private static final double DEF_GRIP_HEIGHT = 30.0; // The default height the upper window border (used as a grip)
    private final Parent root; // The actual wrapping pane that wraps both the content and the arrow
    private final AnchorPane mainPane; // The Pane that will hold the future content of the window
    private final Polygon arrowPolygon; // The Polygon that will form the arrow to point from the window towards a Node
    private Node content; // The reference for the (changeable) window content
    private Point2D lastArrowPoint;
    private double lastWidth, lastHeight, lastX, lastY, difX, difY;
    private EventDispatchChain lastChain;
    private double boarderWidth; // The width of the window borders
    private double gripHeight; // The height the upper window border (used as a grip)

    /**
     * A constructor that specifies the window boarders' width and grip height.
     *
     * @param boarderWidth  specifies the left, bottom, and right window borders' width.
     * @param gripHeight     specifies the top/grip window boarder height.
     */
    public FloatingWindow(double boarderWidth, double gripHeight) {
        this.root = this.getScene().getRoot();
        this.mainPane = new AnchorPane();
        this.arrowPolygon = new Polygon();

        this.setAutoHide(true);
        this.setConsumeAutoHidingEvents(false);
        URL cssFile = this.getClass().getResource(FloatingWindow.CSS_RESOURCE);
        if (cssFile == null) {
            throw new MissingResourceException("Missing '" + FloatingWindow.CSS_RESOURCE + "' resource.",
                this.getClass().getName(), FloatingWindow.CSS_RESOURCE);
        }
        this.root.getStylesheets().add(cssFile.toExternalForm());
        this.mainPane.getStyleClass().add("wrap-pane");
        this.arrowPolygon.getStyleClass().add("arrow-poly");
        switch (this.root) {
            case Group groupRoot -> groupRoot.getChildren().addAll(this.arrowPolygon, this.mainPane);
            case Pane paneRoot -> paneRoot.getChildren().addAll(this.arrowPolygon, this.mainPane);
            default -> throw new IllegalStateException("The content of the FloatingWindow can't be accessed");
        }
        this.boarderWidth = boarderWidth;
        this.gripHeight = gripHeight;
        this.prepareEvents();
    }

    /**
     * Default constructor with default window borders.
     */
    public FloatingWindow() {
        this(FloatingWindow.DEF_BORDER_WIDTH, FloatingWindow.DEF_GRIP_HEIGHT);
    }

    /**
     * Gets the root parent for this floating window (exposed mainly for CSS styling).
     *
     * @return  the root parent for this floating window.
     */
    public Parent getRoot() {
        return this.root;
    }

    /**
     * Gets the main Pane (AnchorPane) that the floating window's content will live in (exposed mainly for CSS styling).
     *
     * @return  the main Pane (AnchorPane) that the floating window's content will live in.
     */
    public AnchorPane getMainPane() {
        return this.mainPane;
    }

    /**
     * Gets the arrow Polygon that shapes the floating window's pointing arrow (exposed mainly for CSS styling).
     *
     * @return  the arrow Polygon that shapes the floating window's pointing arrow.
     */
    public Polygon getArrowPolygon() {
        return arrowPolygon;
    }

    /**
     * Gets the width of this floating window boarder (virtual border actually).
     *
     * @return  the width of this floating window boarder.
     */
    public double getBoarderWidth() {
        return this.boarderWidth;
    }

    /**
     * Sets a new window border width for this floating window. It might be preferred to set this property while the
     * floating window is not showing, but it works while it's showing anyway.
     *
     * @param boarderWidth  the new window border width.
     */
    public void setBoarderWidth(double boarderWidth) {
        this.boarderWidth = boarderWidth;
        if (this.content != null) {
            AnchorPane.setRightAnchor(this.content, this.boarderWidth);
            AnchorPane.setBottomAnchor(this.content, this.boarderWidth);
            AnchorPane.setLeftAnchor(this.content, this.boarderWidth);
        }
    }

    /**
     * Gets the height of this floating window grip (virtual grip actually).
     *
     * @return  the height of the window grip
     */
    public double getGripHeight() {
        return this.gripHeight;
    }

    /**
     * Sets a new window grip height for this floating window. It might be preferred to set this property while the
     * floating window is not showing, but it works while it's showing anyway.
     *
     * @param gripHeight the new window grip height.
     */
    public void setGripHeight(double gripHeight) {
        this.gripHeight = gripHeight;
        if (this.content != null) {
            AnchorPane.setTopAnchor(this.content, this.gripHeight);
        }
    }

    /**
     * Gets the current single content of this floating window.
     *
     * @return  the content node of this floating window or null if no content.
     */
    public Node getContent() {
        return this.content;
    }

    /**
     * Sets the new content of this floating window. The old content (if any) will be cleared before adding new content.
     * It is better to call this method while the floating window is not showing; especially when the calling thread is
     * not a JavaFX Thread (like a test thread).
     *
     * @param content   the new content to be added to this floating window.
     */
    public void setContent(Node content) {
        this.clearContent();
        if (content != null) {
            this.content = content;
            AnchorPane.setTopAnchor(content, this.gripHeight);
            AnchorPane.setRightAnchor(content, this.boarderWidth);
            AnchorPane.setBottomAnchor(content, this.boarderWidth);
            AnchorPane.setLeftAnchor(content, this.boarderWidth);
            this.mainPane.getChildren().add(content);
        }
    }

    /**
     * Clears the current floating window content (if any).
     */
    public void clearContent() {
        if (this.content != null) {
            AnchorPane.clearConstraints(this.content);
            this.content = null;
            this.mainPane.getChildren().clear();
        }
    }

    /**
     * Shows the floating window at the specified location on the screen. It also allows specifying the pointing arrow
     * position and the owner Node. The owner Node is important because this floating window will not auto-hide pressing
     * or clicking on the owner Node, while it will hide when pressing/clicking anywhere else outside this floating
     * window. The owner Node should NOT be null and must be associated with a 'javafx.stage.Window' on the Scene.
     *
     * @param ownerNode the owner Node of this floating window. It should NOT be null and must be associated with a
     *                  'javafx.stage.Window' on the Scene.
     * @param windowX   the X position of this floating window in screen coordinates.
     * @param windowY   the Y position of this floating window in screen coordinates.
     * @param width     the width of this floating window.
     * @param height    the height of this floating window.
     * @param arrowX    the X position of the head of the arrow.
     * @param arrowY    the Y position of the head of the arrow.
     */
    public void showAt(
            Node ownerNode, double windowX, double windowY, double width, double height, double arrowX, double arrowY) {

        this.lastWidth = width;
        this.lastHeight = height;
        Bounds winBounds = new BoundingBox(windowX, windowY, width, height);
        this.lastArrowPoint = new Point2D(arrowX, arrowY);
        Point2D newPosition = this.updatePositions(winBounds);
        this.lastChain = ownerNode.buildEventDispatchChain(new SimpleChain());
        this.show(ownerNode, newPosition.getX(), newPosition.getY());
    }

    /**
     * Shows the floating window based on a direction related to a specified Node. It also allows specifying the
     * pointing arrow position based on another/same specified node and also specifying the owner Node. The owner Node
     * is important because this floating window will not auto-hide pressing or clicking on the owner Node, while it
     * will hide when pressing/clicking anywhere else outside this floating window. The owner Node should NOT be null
     * and must be associated with a 'javafx.stage.Window' on the Scene.
     *
     * @param ownerNode         the owner Node of this floating window. It should NOT be null and must be associated
     *                          with a 'javafx.stage.Window' on the Scene.
     * @param width       the width of this floating window.
     * @param height      the height of this floating window.
     * @param positionRelatedTo the node that this floating window will be positioned based on.
     * @param xShift            the X shift of this floating window position from the 'positionRelatedTo' node.
     * @param yShift            the Y shift of this floating window position from the 'positionRelatedTo' node.
     * @param pointAt           the node that the arrow will point at.
     * @param direction         the direction where this floating window will appear based on 'positionRelatedTo' node.
     */
    public void showAt(Node ownerNode, double width, double height, Node positionRelatedTo, double xShift,
                       double yShift, Node pointAt, Side direction) {

        double winX, winY, arrX, arrY;
        Bounds relBounds = positionRelatedTo.localToScreen(
                new BoundingBox(
                        positionRelatedTo.getBoundsInLocal().getMinX() + xShift,
                        positionRelatedTo.getBoundsInLocal().getMinY() + yShift,
                        positionRelatedTo.getBoundsInLocal().getWidth(),
                        positionRelatedTo.getBoundsInLocal().getHeight()
                )
        );
        Bounds atBounds = pointAt.localToScreen(pointAt.getBoundsInLocal());

        winX = winY = arrX = arrY = 0.0;
        switch (direction) {
            case TOP -> {
                winX = relBounds.getMinX();
                winY = relBounds.getMinY() - height;
                arrX = atBounds.getWidth() / 2.0 + atBounds.getMinX();
                arrY = atBounds.getMinY();
            }
            case LEFT -> {
                winX = relBounds.getMinX() - width;
                winY = relBounds.getMinY();
                arrX = atBounds.getMinX();
                arrY = atBounds.getHeight() / 2.0 + atBounds.getMinY();
            }
            case BOTTOM -> {
                winX = relBounds.getMinX();
                winY = relBounds.getMaxY();
                arrX = atBounds.getWidth() / 2.0 + atBounds.getMinX();
                arrY = atBounds.getMaxY();
            }
            case RIGHT -> {
                winX = relBounds.getMaxX();
                winY = relBounds.getMinY();
                arrX = atBounds.getMaxX();
                arrY = atBounds.getHeight() / 2.0 + atBounds.getMinY();
            }
        }
        this.showAt(ownerNode, winX, winY, width, height, arrX, arrY);
    }

    /**
     * Shows the floating window based on a direction related to owner-node while pointing to another node (can be same
     * as owner-node). The owner Node is important because this floating window will not auto-hide pressing or clicking
     * on the owner Node, while it will hide when pressing/clicking anywhere else outside this floating window. The
     * owner Node should NOT be null and must be associated with a 'javafx.stage.Window' on the Scene.
     * @param ownerNode the owner Node of this floating window. It should NOT be null and must be associated with
     *                  a 'javafx.stage.Window' on the Scene.
     * @param pointAt   the node that the arrow will point at.
     * @param width     the width of this floating window.
     * @param height    the height of this floating window.
     * @param shift     the X and Y shift of the floating window position from the owner-node.
     * @param upDown    'true' to specify the direction where this floating window appears will be 'Up' or 'Down' from
     *                  the 'ownerNode', otherwise 'false', to specify the direction where this floating window appears
     *                  will be 'Left' or 'Right' from the 'ownerNode'.
     */
    public void showAt(Node ownerNode, Node pointAt, double width, double height, double shift, boolean upDown) {
        Bounds bounds = ownerNode.localToScreen(ownerNode.getBoundsInLocal());
        Screen screen = Screen.getScreensForRectangle(bounds.getCenterX(), bounds.getCenterY(), 0.0, 0.0).getFirst();
        if (upDown) {
            if (bounds.getCenterY() > screen.getBounds().getMinY() + (screen.getBounds().getHeight() / 2.0)) {
                this.showAt(ownerNode, width, height, ownerNode, -shift, -shift, pointAt, Side.TOP);
            } else {
                this.showAt(ownerNode, width, height, ownerNode, -shift, shift, pointAt, Side.BOTTOM);
            }
        } else {
            if (bounds.getCenterX() > screen.getBounds().getMinX() + (screen.getBounds().getWidth() / 2.0)) {
                this.showAt(ownerNode, width, height, ownerNode, -shift, shift, pointAt, Side.LEFT);
            } else {
                this.showAt(ownerNode, width, height, ownerNode, shift, shift, pointAt, Side.RIGHT);
            }
        }
    }

    /**
     * Shows the floating window based on a direction related to owner-node and also pointing at owner-node. The owner
     * Node is important because this floating window will not auto-hide pressing or clicking on the owner Node, while
     * it will hide when pressing/clicking anywhere else outside this floating window. The owner Node should NOT be null
     * and must be associated with a 'javafx.stage.Window' on the Scene.
     * @param ownerNode the owner Node of this floating window. It should NOT be null and must be associated with
     *                  a 'javafx.stage.Window' on the Scene. The floating-window's arrow will be pointing at this node
     *                  too when using this method.
     * @param width     the width of this floating window.
     * @param height    the height of this floating window.
     * @param shift     the X and Y shift of the floating window position from the owner-node.
     * @param upDown    'true' to specify the direction where this floating window appears will be 'Up' or 'Down' from
     *                  the 'ownerNode', otherwise 'false', to specify the direction where this floating window appears
     *                  will be 'Left' or 'Right' from the 'ownerNode'.
     */
    public void showAt(Node ownerNode, double width, double height, double shift, boolean upDown) {
        this.showAt(ownerNode, ownerNode, width, height, shift, upDown);
    }

    /**
     * A private method used just to organize the handling of events.
     */
    private void prepareEvents() {
        this.mainPane.setOnMousePressed(ev -> { // Save mouse's position diff in case a drag event follows
            this.difX = ev.getScreenX() - this.lastX;
            this.difY = ev.getScreenY() - this.lastY;
        });
        this.mainPane.setOnMouseDragged( // Move the floating window when dragged
            ev -> this.updatePositions(
                new BoundingBox(
                    ev.getScreenX() - this.difX,
                    ev.getScreenY() - this.difY,
                    this.lastWidth,
                    this.lastHeight
                )
            )
        );
        this.getScene().addEventFilter(KeyEvent.KEY_PRESSED, ev -> { // Pass down those events to owner
            if (ev.getCode() == KeyCode.TAB || ev.getCode() == KeyCode.ESCAPE) {
                this.hide();
                this.getOwnerNode().fireEvent(ev.copyFor(this.getOwnerNode(), this.getOwnerNode()));
                ev.consume();
            }
            if (
                ev.getCode() == KeyCode.TAB
                    || ev.getCode() == KeyCode.LEFT
                    || ev.getCode() == KeyCode.RIGHT
                    || (ev.getCode() == KeyCode.A && ev.isControlDown())
            ) {
                this.lastChain.dispatchEvent(ev.copyFor(this.getOwnerNode(), this.getOwnerNode()));
                this.lastChain = this.getOwnerNode().buildEventDispatchChain(new SimpleChain());
                ev.consume();
            }
        });
    }

    /**
     * A private method used to update the position (used by dragged event too).
     *
     * @param newBounds new bounds, in screen coordinates, for the inside pane (that is shown as the virtual window).
     * @return          the position of the inside pane (that is shown as the virtual window).
     */
    private Point2D updatePositions(Bounds newBounds) {
        // Those next 4 variables are the maximum possible bounds so that the floating window can contain all
        double newX = Math.min(newBounds.getMinX(), this.lastArrowPoint.getX());
        double newY = Math.min(newBounds.getMinY(), this.lastArrowPoint.getY());
        double newWidth = Math.max(newBounds.getMaxX(), this.lastArrowPoint.getX()) - newX;
        double newHeight = Math.max(newBounds.getMaxY(), this.lastArrowPoint.getY()) - newY;
        // Working screen visual area
        Rectangle2D scr = Screen.getScreensForRectangle(newX, newY, newWidth, newHeight).getFirst().getVisualBounds();
        double xDif = 0.0, yDif = 0.0; // Help to keep floating window inside screen

        if (newWidth > scr.getWidth()) {
            newWidth = scr.getWidth();
        }
        if (newHeight > scr.getHeight()) {
            newHeight = scr.getHeight();
        }
        if (newX < scr.getMinX()) {
            xDif = scr.getMinX() - newX;
            newX += xDif;
        }
        if (newY < scr.getMinY()) {
            yDif = scr.getMinY() - newY;
            newY += yDif;
        }
        if (newX + newWidth > scr.getMaxX()) {
            xDif = scr.getMaxX() - newX - newWidth;
            newX += xDif;
        }
        if (newY + newHeight > scr.getMaxY()) {
            yDif = scr.getMaxY() - newY - newHeight;
            newY += yDif;
        }

        // Update floating window bounds
        this.setX(newX);
        this.setY(newY);
        this.setWidth(newWidth);
        this.setHeight(newHeight);

        // Keep last X and Y for the floating window dragging events
        this.lastX = newBounds.getMinX() + xDif;
        this.lastY = newBounds.getMinY() + yDif;

        newBounds = this.root.screenToLocal(newBounds); // Update bounds based on local coordinates
        // Set inside pane bounds
        this.mainPane.setLayoutX(newBounds.getMinX() + xDif);
        this.mainPane.setLayoutY(newBounds.getMinY() + yDif);
        this.mainPane.setPrefWidth(newBounds.getWidth());
        this.mainPane.setPrefHeight(newBounds.getHeight());

        this.updateArrow(); // Update arrow location/direction
        return new Point2D(newX, newY);
    }

    /**
     * A private method used to update the shape and position of the arrow pointer.
     */
    private void updateArrow() {
        Point2D arrLocalPoint = this.root.screenToLocal(this.lastArrowPoint.getX(), this.lastArrowPoint.getY());
        this.arrowPolygon.getPoints().clear();
        this.arrowPolygon.getPoints().add(arrLocalPoint.getX()); // Set tip of arrow X
        this.arrowPolygon.getPoints().add(arrLocalPoint.getY()); // Set tip of arrow Y
        // The radius of the imaginary circle that the arrow starts on
        double radiusLen = Math.min(this.mainPane.getPrefWidth(), this.mainPane.getPrefHeight()) / 3.0;
        // Projection of center line (arrow-tip-center) on X-axis
        double cenLenOnX = this.mainPane.getPrefWidth() / 2.0 + this.mainPane.getLayoutX() - arrLocalPoint.getX();
        // Projection of center line (arrow-tip-center) on Y-axis
        double cenLenOnY = this.mainPane.getPrefHeight() / 2.0 + this.mainPane.getLayoutY() - arrLocalPoint.getY();
        double cenLen = Math.sqrt(cenLenOnX * cenLenOnX + cenLenOnY * cenLenOnY); // Center line length
        // Tangent line length (arrow-tip-tangentpoint)
        double tanLen = Math.sqrt(cenLen * cenLen - radiusLen * radiusLen);
        double angle = Math.asin(radiusLen / cenLen); // Angle between cenLen and tanLen
        // Compliment angle to X-axis (between cenLen and X-axis)
        double complimentAng = Math.atan2(cenLenOnY, cenLenOnX);
        double thetaPositive = complimentAng + angle; // The angles between X-axis and the positive tangent
        double thetaNegative = complimentAng - angle; // The angles between X-axis and the negative tangent
        // Add positive tangent X
        this.arrowPolygon.getPoints().add(tanLen * Math.cos(thetaPositive) + arrLocalPoint.getX());
        // Add positive tangent Y
        this.arrowPolygon.getPoints().add(tanLen * Math.sin(thetaPositive) + arrLocalPoint.getY());
        // Add negative tangent X
        this.arrowPolygon.getPoints().add(tanLen * Math.cos(thetaNegative) + arrLocalPoint.getX());
        // Add negative tangent Y
        this.arrowPolygon.getPoints().add(tanLen * Math.sin(thetaNegative) + arrLocalPoint.getY());
    }
}
