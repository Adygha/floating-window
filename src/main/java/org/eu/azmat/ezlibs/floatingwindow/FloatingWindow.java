/*******************************************************************************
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
 ******************************************************************************/

package org.eu.azmat.ezlibs.floatingwindow;

import javafx.event.Event;
import javafx.event.EventDispatchChain;
import javafx.event.EventDispatcher;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.stage.Popup;
import javafx.stage.Screen;

import java.util.Deque;
import java.util.LinkedList;

public class FloatingWindow extends Popup {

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

    private static final double WIN_BORDER = 4.0;
    private final AnchorPane mainPane;
    private final Polygon arrow;
    private final Pane wrapPane;
    private Node content;
    private Point2D lastArrowPoint;
    private double lastWidth, lastHeight, lastX, lastY, difX, difY;
    private EventDispatchChain lastChain;

    public FloatingWindow() {
        this.mainPane = new AnchorPane();
        this.arrow = new Polygon();
        this.wrapPane = new Pane();

        this.setAutoHide(true);
        this.setConsumeAutoHidingEvents(false);
        this.mainPane.setStyle("-fx-background-color: skyblue; -fx-border-style: dotted; -fx-border-radius: 5; -fx-background-radius: 5;");
        this.arrow.setFill(Color.SKYBLUE);
        this.wrapPane.getChildren().addAll(this.arrow, this.mainPane);
        this.getContent().add(this.wrapPane);
        this.prepareEvents();
    }

    public void setContent(Node newContent) {
        this.clearContent();
        if (newContent != null) {
            this.content = newContent;
            AnchorPane.setTopAnchor(newContent, FloatingWindow.WIN_BORDER);
            AnchorPane.setRightAnchor(newContent, FloatingWindow.WIN_BORDER);
            AnchorPane.setBottomAnchor(newContent, FloatingWindow.WIN_BORDER);
            AnchorPane.setLeftAnchor(newContent, FloatingWindow.WIN_BORDER);
            this.mainPane.getChildren().add(newContent);
        }
    }

    public void clearContent() {
        if (this.content != null) {
            AnchorPane.clearConstraints(this.content);
            this.content = null;
            this.mainPane.getChildren().clear();
        }
    }

    public void showAt(Node ownerNode, double windowX, double windowY, double windowWidth, double windowHeight, double arrowX, double arrowY) {
        this.lastWidth = windowWidth;
        this.lastHeight = windowHeight;
        Bounds winBounds = new BoundingBox(windowX, windowY, windowWidth, windowHeight);
        this.lastArrowPoint = new Point2D(arrowX, arrowY);
        Point2D newPosition = this.updatePositions(winBounds);
        this.lastChain = ownerNode.buildEventDispatchChain(new SimpleChain());
        this.show(ownerNode, newPosition.getX(), newPosition.getY());
    }

    public void showAt(Node ownerNode, double windowWidth, double windowHeight, Node positionRelatedTo, double xShift, double yShift, Node pointAt, Side direction) {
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
                winY = relBounds.getMinY() - windowHeight;
                arrX = atBounds.getWidth() / 2.0 + atBounds.getMinX();
                arrY = atBounds.getMinY();
            }
            case LEFT -> {
                winX = relBounds.getMinX() - windowWidth;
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
        this.showAt(ownerNode, winX, winY, windowWidth, windowHeight, arrX, arrY);
    }

    private void prepareEvents() {
        this.mainPane.setOnMousePressed(ev -> {
            this.difX = ev.getScreenX() - this.lastX;
            this.difY = ev.getScreenY() - this.lastY;
        });
        this.mainPane.setOnMouseDragged(ev -> this.updatePositions(new BoundingBox(ev.getScreenX() - this.difX, ev.getScreenY() - this.difY, this.lastWidth, this.lastHeight)));
        this.getScene().addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.TAB || ev.getCode() == KeyCode.ESCAPE) {
                this.hide();
                this.getOwnerNode().fireEvent(ev.copyFor(this.getOwnerNode(), this.getOwnerNode()));
                ev.consume();
            }
            if (ev.getCode() == KeyCode.TAB || ev.getCode() == KeyCode.LEFT || ev.getCode() == KeyCode.RIGHT || (ev.getCode() == KeyCode.A && ev.isControlDown())) {
                this.lastChain.dispatchEvent(ev.copyFor(this.getOwnerNode(), this.getOwnerNode()));
                this.lastChain = this.getOwnerNode().buildEventDispatchChain(new SimpleChain());
                ev.consume();
            }
        });
    }

    private Point2D updatePositions(Bounds newBounds) {
        double newX = Math.min(newBounds.getMinX(), this.lastArrowPoint.getX());
        double newY = Math.min(newBounds.getMinY(), this.lastArrowPoint.getY());
        double newWidth = Math.max(newBounds.getMaxX(), this.lastArrowPoint.getX()) - newX;
        double newHeight = Math.max(newBounds.getMaxY(), this.lastArrowPoint.getY()) - newY;
        Rectangle2D scrBounds = Screen.getScreensForRectangle(newX, newY, newWidth, newHeight).getFirst().getVisualBounds();
        double xDif = 0.0, yDif = 0.0;

        if (newWidth > scrBounds.getWidth()) {
            newWidth = scrBounds.getWidth();
        }
        if (newHeight > scrBounds.getHeight()) {
            newHeight = scrBounds.getHeight();
        }
        if (newX < scrBounds.getMinX()) {
            xDif = scrBounds.getMinX() - newX;
            newX += xDif;
        }
        if (newY < scrBounds.getMinY()) {
            yDif = scrBounds.getMinY() - newY;
            newY += yDif;
        }
        if (newX + newWidth > scrBounds.getMaxX()) {
            xDif = scrBounds.getMaxX() - newX - newWidth;
            newX += xDif;
        }
        if (newY + newHeight > scrBounds.getMaxY()) {
            yDif = scrBounds.getMaxY() - newY - newHeight;
            newY += yDif;
        }

        this.setX(newX);
        this.setY(newY);
        this.setWidth(newWidth);
        this.setHeight(newHeight);

        this.lastX = newBounds.getMinX() + xDif;
        this.lastY = newBounds.getMinY() + yDif;

        newBounds = this.wrapPane.screenToLocal(newBounds);
        this.mainPane.setLayoutX(newBounds.getMinX() + xDif);
        this.mainPane.setLayoutY(newBounds.getMinY() + yDif);
        this.mainPane.setPrefWidth(newBounds.getWidth());
        this.mainPane.setPrefHeight(newBounds.getHeight());
        this.updateArrow();
        return new Point2D(newX, newY);
    }

    private void updateArrow() {
        Point2D arrLocalPoint = this.wrapPane.screenToLocal(this.lastArrowPoint.getX(), this.lastArrowPoint.getY());
        this.arrow.getPoints().clear();
        this.arrow.getPoints().add(arrLocalPoint.getX());
        this.arrow.getPoints().add(arrLocalPoint.getY());
        double radiusLen = Math.min(this.mainPane.getPrefWidth(), this.mainPane.getPrefHeight()) / 3.0;
        double cenLenOnX = this.mainPane.getPrefWidth() / 2.0 + this.mainPane.getLayoutX() - arrLocalPoint.getX();
        double cenLenOnY = this.mainPane.getPrefHeight() / 2.0 + this.mainPane.getLayoutY() - arrLocalPoint.getY();
        double cenLen = Math.sqrt(cenLenOnX * cenLenOnX + cenLenOnY * cenLenOnY);
        double tanLen = Math.sqrt(cenLen * cenLen - radiusLen * radiusLen);
        double angle = Math.asin(radiusLen / cenLen);
        double complimentAng = Math.atan2(cenLenOnY, cenLenOnX);
        double thetaPositive = complimentAng + angle;
        double thetaNegative = complimentAng - angle;
        this.arrow.getPoints().add(tanLen * Math.cos(thetaPositive) + arrLocalPoint.getX());
        this.arrow.getPoints().add(tanLen * Math.sin(thetaPositive) + arrLocalPoint.getY());
        this.arrow.getPoints().add(tanLen * Math.cos(thetaNegative) + arrLocalPoint.getX());
        this.arrow.getPoints().add(tanLen * Math.sin(thetaNegative) + arrLocalPoint.getY());
    }
}
