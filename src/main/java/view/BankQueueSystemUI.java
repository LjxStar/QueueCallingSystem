package view;

import model.Customer;
import model.enums.BusinessTypeEnum;
import service.QueueMachineService;
import thread.ThreadStarter;
import utils.DateUtil;
import utils.LogUtil;
import utils.QueueMachineSingleton;
import utils.VoiceUtil;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Date;
import java.util.concurrent.LinkedBlockingQueue;

public class BankQueueSystemUI extends JFrame {

    // 全局叫号机单例
    private final QueueMachineService queueMachine;
    // --- GUI 核心组件声明（全部保留）---
    private JLabel lblLedDisplay; // LED呼叫大屏
    private JLabel lblSystemTime; // 系统时间标签
    // 客户排队队列 JList 及其数据模型
    private JList<String> listNormal;
    private JList<String> listSpecial;
    private JList<String> listVip;
    private DefaultListModel<String> modelNormal;
    private DefaultListModel<String> modelSpecial;
    private DefaultListModel<String> modelVip;
    // 6个业务窗口组件卡片
    private WindowCard[] windowCards;
    // 统计面板标签
    private JLabel lblNormalCountVal;
    private JLabel lblSpecialCountVal;
    private JLabel lblVipCountVal;
    private JLabel lblTotalCountVal;
    // 系统运行控制
    private JButton btnToggleSystem;
    private JButton btnToggleAuto;
    private JButton btnToggleMute;
    private JButton[] btnManualCall;
    private JLabel lblEngineStatus;
    private boolean isAutoCalling = false;
    private boolean isMuted = false;
    // 日志面板
    private JTextArea txtLog;
    private JScrollPane logScroll;
    private JButton btnToggleLog;
    private boolean isLogVisible = true;
    private Timer uiRefreshTimer;
    private Timer timeTimer;
    // 系统运行标记
    private volatile boolean isRunning = false;
    private volatile boolean isShuttingDown = false;

    public BankQueueSystemUI() {
        // 获取全局唯一叫号机
        queueMachine = QueueMachineSingleton.getInstance();

        // 窗口关闭时清理资源
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                cleanupAndExit();
            }
        });

        // 1. 初始化窗口基本属性
        setTitle("智能银行营业厅排队叫号系统");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 750);
        setMinimumSize(new Dimension(950, 680));
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout(10, 10));

        // 设置全局统一字体与柔和背景色
        initGlobalTheme();

        // 2. 初始化核心数据模型
        modelNormal = new DefaultListModel<>();
        modelSpecial = new DefaultListModel<>();
        modelVip = new DefaultListModel<>();

        // 3. 构建各个UI功能区域
        createNorthPanel();      // 顶部系统状态与LED区
        createWestPanel();       // 左侧排队队列展示区
        createCenterPanel();     // 中间窗口服务区 + 数据统计看板
        createSouthPanel();      // 底部系统按钮与运行日志区

        // 4. 绑定按钮事件
        initActionListeners();

        // 5. 启动系统时间刷新
        startTimeCounter();

        // 6. 启动界面数据定时刷新（1秒刷新一次队列、统计）
        startUiRefreshTimer();
    }

    // --- 启动主入口函数 ---
    public static void runSystem() {
        // Swing EDT线程初始化界面
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {
                }

                BankQueueSystemUI frame = new BankQueueSystemUI();
                frame.setVisible(true);
            }
        });
    }

    /**
     * 设置基础的主题调色（扁平化色调）
     */
    private void initGlobalTheme() {
        getContentPane().setBackground(new Color(240, 244, 248));
        UIManager.put("Label.font", new Font("微软雅黑", Font.PLAIN, 12));
        UIManager.put("Button.font", new Font("微软雅黑", Font.BOLD, 12));
    }

    /**
     * 1. 顶部区域：系统标题 + LED排队看板
     */
    private void createNorthPanel() {
        JPanel northPanel = new JPanel();
        northPanel.setLayout(new BorderLayout(5, 5));
        northPanel.setBackground(new Color(41, 128, 185)); // 优雅海蓝色背景
        northPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        // 标题信息
        JLabel lblTitle = new JLabel("智慧银行营业厅服务监督与叫号控制中心");
        lblTitle.setFont(new Font("微软雅黑", Font.BOLD, 18));
        lblTitle.setForeground(Color.WHITE);
        northPanel.add(lblTitle, BorderLayout.WEST);

        // 系统当前时间
        lblSystemTime = new JLabel("系统时间: " + DateUtil.formatDateTime(new Date()));
        lblSystemTime.setFont(new Font("微软雅黑", Font.BOLD, 14));
        lblSystemTime.setForeground(new Color(236, 240, 241));
        northPanel.add(lblSystemTime, BorderLayout.EAST);

        // 仿真 LED 电子呼叫屏
        JPanel ledPanel = new JPanel(new BorderLayout());
        ledPanel.setBackground(new Color(30, 30, 30)); // 电子屏深灰色背景
        ledPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(52, 73, 94), 3),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));

        lblLedDisplay = new JLabel("系统就绪，请点击 “启动系统” 按钮开启叫号引擎...", JLabel.CENTER);
        lblLedDisplay.setFont(new Font("微软雅黑", Font.BOLD, 22));
        lblLedDisplay.setForeground(new Color(241, 196, 15)); // 经典电子黄字
        ledPanel.add(lblLedDisplay, BorderLayout.CENTER);

        // 组合
        JPanel container = new JPanel(new BorderLayout(5, 5));
        container.setOpaque(false);
        container.add(northPanel, BorderLayout.NORTH);
        container.add(ledPanel, BorderLayout.CENTER);

        getContentPane().add(container, BorderLayout.NORTH);
    }

    /**
     * 2. 左侧区域：三大类别客户队列排队列表 (JList)
     */
    private void createWestPanel() {
        JPanel westPanel = new JPanel(new GridLayout(1, 3, 8, 0));
        westPanel.setPreferredSize(new Dimension(320, 0));
        westPanel.setOpaque(false);
        westPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));

        // 2.1 普通客户队列
        listNormal = new JList<>(modelNormal);
        setupQueueList(listNormal, "普通客户通道", new Color(52, 152, 219), westPanel);

        // 2.2 特殊客户队列 (军人/残疾/老人优先)
        listSpecial = new JList<>(modelSpecial);
        setupQueueList(listSpecial, "特殊群体通道", new Color(230, 126, 34), westPanel);

        // 2.3 VIP 客户队列
        listVip = new JList<>(modelVip);
        setupQueueList(listVip, "VIP 贵宾通道", new Color(155, 89, 182), westPanel);

        getContentPane().add(westPanel, BorderLayout.WEST);
    }

    /**
     * 辅助方法：美化并装配 JList 排队列表
     */
    private void setupQueueList(JList<String> list, String title, Color titleColor, JPanel parent) {
        list.setBackground(Color.WHITE);
        list.setFont(new Font("微软雅黑", Font.BOLD, 15));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // 设置列表单元格高度
        list.setFixedCellHeight(26);

        JScrollPane scrollPane = new JScrollPane(list);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(titleColor, 2, true),
                title,
                TitledBorder.LEADING,
                TitledBorder.TOP,
                new Font("微软雅黑", Font.BOLD, 13),
                titleColor
        ));
        parent.add(scrollPane);
    }

    /**
     * 3. 中间区域：6个业务窗口监控 (Grid 2x3) + 运行数据统计看板
     */
    private void createCenterPanel() {
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 10));

        // 3.1 6个业务窗口状态展示面板 (2行3列)
        JPanel windowsContainer = new JPanel(new GridLayout(2, 3, 10, 10));
        windowsContainer.setOpaque(false);

        windowCards = new WindowCard[6];
        // 窗口配置分配：1-4普通，5特殊，6VIP（匹配需求文档）
        windowCards[0] = new WindowCard(1, "普通服务窗口");
        windowCards[1] = new WindowCard(2, "普通服务窗口");
        windowCards[2] = new WindowCard(3, "普通服务窗口");
        windowCards[3] = new WindowCard(4, "普通服务窗口");
        windowCards[4] = new WindowCard(5, "特殊业务窗口");
        windowCards[5] = new WindowCard(6, "VIP贵宾窗口");

        for (WindowCard card : windowCards) {
            windowsContainer.add(card);
        }
        centerPanel.add(windowsContainer, BorderLayout.CENTER);

        // 3.2 业务数据统计区面板
        JPanel statsPanel = new JPanel(new GridLayout(1, 4, 10, 0));
        statsPanel.setPreferredSize(new Dimension(0, 65));
        statsPanel.setBackground(Color.WHITE);
        statsPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1, true),
                "营业厅实时业务运行统计数据",
                TitledBorder.LEADING,
                TitledBorder.TOP,
                new Font("微软雅黑", Font.BOLD, 12),
                new Color(44, 62, 80)
        ));

        lblNormalCountVal = createStatItem(statsPanel, "普通客户:", "0人", new Color(52, 152, 219));
        lblSpecialCountVal = createStatItem(statsPanel, "特殊客户:", "0人", new Color(230, 126, 34));
        lblVipCountVal = createStatItem(statsPanel, "VIP客户:", "0人", new Color(155, 89, 182));
        lblTotalCountVal = createStatItem(statsPanel, "今日接待总数:", "0人", new Color(46, 204, 113));

        centerPanel.add(statsPanel, BorderLayout.SOUTH);

        getContentPane().add(centerPanel, BorderLayout.CENTER);
    }

    /**
     * 辅助方法：创建统计卡片的子项标签并返回动态变量引用
     */
    private JLabel createStatItem(JPanel parent, String labelName, String initVal, Color color) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 2));
        item.setOpaque(false);

        JLabel name = new JLabel(labelName);
        name.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        name.setForeground(Color.GRAY);

        JLabel val = new JLabel(initVal);
        val.setFont(new Font("微软雅黑", Font.BOLD, 14));
        val.setForeground(color);

        item.add(name);
        item.add(val);
        parent.add(item);
        return val;
    }

    /**
     * 4. 底部区域：系统操作物理按键 + 流水日志面板
     */
    private void createSouthPanel() {
        JPanel southPanel = new JPanel(new BorderLayout(5, 5));
        southPanel.setOpaque(false);
        southPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        // 4.1 核心控制面板（两行布局）
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBackground(new Color(228, 233, 237));
        controlPanel.setBorder(BorderFactory.createLineBorder(new Color(200, 205, 210), 1));

        // --- 第一行：系统启停 + 自动叫号启停 + 静音 + 引擎状态（最后） ---
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        row1.setOpaque(false);

        // 按钮1：启动/关闭系统
        btnToggleSystem = new JButton("启动系统");
        btnToggleSystem.setPreferredSize(new Dimension(125, 32));
        btnToggleSystem.setBackground(new Color(130, 224, 170));
        btnToggleSystem.setForeground(Color.BLACK);
        btnToggleSystem.setFocusPainted(false);

        // 按钮2：启动/关闭自动叫号
        btnToggleAuto = new JButton("启动自动叫号");
        btnToggleAuto.setPreferredSize(new Dimension(140, 32));
        btnToggleAuto.setBackground(new Color(130, 224, 170));
        btnToggleAuto.setForeground(Color.BLACK);
        btnToggleAuto.setEnabled(false);
        btnToggleAuto.setFocusPainted(false);

        // 按钮3：静音/取消静音（放在自动叫号右边）
        btnToggleMute = new JButton("关闭音量");
        btnToggleMute.setPreferredSize(new Dimension(100, 32));
        btnToggleMute.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        btnToggleMute.setBackground(new Color(185, 190, 195));
        btnToggleMute.setForeground(Color.BLACK);
        btnToggleMute.setFocusPainted(false);

        // 引擎状态标签（放在最后）
        JLabel lblStatusText = new JLabel("引擎状态: ");
        lblStatusText.setFont(new Font("微软雅黑", Font.PLAIN, 12));

        lblEngineStatus = new JLabel("已停止");
        lblEngineStatus.setFont(new Font("微软雅黑", Font.BOLD, 12));
        lblEngineStatus.setForeground(new Color(192, 57, 43));

        row1.add(btnToggleSystem);
        row1.add(btnToggleAuto);
        row1.add(btnToggleMute);
        row1.add(lblStatusText);
        row1.add(lblEngineStatus);

        // --- 第二行：6个窗口手动叫号按钮 + 隐藏日志按钮（末尾） ---
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        row2.setOpaque(false);

        btnManualCall = new JButton[6];
        Color[] manualBtnColors = {
                new Color(130, 190, 245),   // 窗口1 普通-蓝(浅)
                new Color(130, 190, 245),   // 窗口2 普通-蓝(浅)
                new Color(130, 190, 245),   // 窗口3 普通-蓝(浅)
                new Color(130, 190, 245),   // 窗口4 普通-蓝(浅)
                new Color(245, 195, 120),   // 窗口5 特殊-橙(浅)
                new Color(195, 150, 210)    // 窗口6 VIP-紫(浅)
        };
        String[] windowTypeNames = {"普通", "普通", "普通", "普通", "特殊", "VIP"};

        for (int i = 0; i < 6; i++) {
            final int winId = i + 1;
            btnManualCall[i] = new JButton("窗口" + winId + " 手动叫号");
            btnManualCall[i].setPreferredSize(new Dimension(130, 32));
            btnManualCall[i].setFont(new Font("微软雅黑", Font.BOLD, 11));
            btnManualCall[i].setBackground(manualBtnColors[i]);
            btnManualCall[i].setForeground(Color.BLACK);
            btnManualCall[i].setFocusPainted(false);
            btnManualCall[i].setEnabled(false);
            btnManualCall[i].setToolTipText(winId + "号" + windowTypeNames[i] + "窗口 - 手动从队列拉取客户叫号");
            row2.add(btnManualCall[i]);
        }

        // 展开/隐藏日志按钮（放在第二行末尾）
        btnToggleLog = new JButton("隐藏日志");
        btnToggleLog.setPreferredSize(new Dimension(110, 32));
        btnToggleLog.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        btnToggleLog.setBackground(new Color(185, 190, 195));
        btnToggleLog.setForeground(Color.BLACK);
        btnToggleLog.setFocusPainted(false);
        row2.add(btnToggleLog);

        controlPanel.add(row1);
        controlPanel.add(row2);

        southPanel.add(controlPanel, BorderLayout.NORTH);

        // 4.2 日志展示文本域
        txtLog = new JTextArea();
        txtLog.setBackground(new Color(43, 43, 43)); // 科技感暗色背景
        txtLog.setForeground(new Color(186, 218, 85)); // 炫酷青柠绿字体
        txtLog.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        txtLog.setEditable(false);
        txtLog.setLineWrap(true);

        logScroll = new JScrollPane(txtLog);
        logScroll.setPreferredSize(new Dimension(0, 110));
        logScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.DARK_GRAY, 1),
                "叫号流转系统实时日志 (流水监控)",
                TitledBorder.LEADING,
                TitledBorder.TOP,
                new Font("微软雅黑", Font.PLAIN, 11),
                Color.DARK_GRAY
        ));

        southPanel.add(logScroll, BorderLayout.CENTER);

        getContentPane().add(southPanel, BorderLayout.SOUTH);
    }

    /**
     * 绑定控制按钮事件
     */
    private void initActionListeners() {
        // 系统启停切换按钮
        btnToggleSystem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isRunning) {
                    stopSystemEngine();
                } else {
                    startSystemEngine();
                }
            }
        });

        // 自动叫号切换按钮
        btnToggleAuto.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isAutoCalling) {
                    stopAutoCallingEngine();
                } else {
                    startAutoCallingEngine();
                }
            }
        });

        // 静音切换按钮
        btnToggleMute.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleMute();
            }
        });

        // 6个窗口手动叫号按钮
        for (int i = 0; i < 6; i++) {
            final int windowId = i + 1;
            btnManualCall[i].addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    manualCallNumber(windowId);
                }
            });
        }

        // 日志折叠按钮
        btnToggleLog.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleLogVisibility();
            }
        });
    }

    /**
     * 启动系统：调用ThreadStarter启动全局客户/窗口线程
     */
    private void startSystemEngine() {
        if (isShuttingDown) {
            appendLog("[系统] 系统正在关闭中，请稍后再试");
            return;
        }
        isRunning = true;
        isAutoCalling = true;

        // 系统按钮切换为停止状态
        btnToggleSystem.setText("停止系统");
        btnToggleSystem.setBackground(new Color(245, 160, 150));

        // 自动叫号按钮同步启用并设为停止状态
        btnToggleAuto.setText("停止自动叫号");
        btnToggleAuto.setBackground(new Color(245, 160, 150));
        btnToggleAuto.setEnabled(true);

        lblEngineStatus.setText("运行中 (自动)");
        lblEngineStatus.setForeground(new Color(39, 174, 96));

        // 禁用手动叫号按钮（自动模式下窗口由后台线程服务）
        for (JButton btn : btnManualCall) {
            btn.setEnabled(false);
        }

        // 窗口初始空闲
        for (WindowCard card : windowCards) {
            card.setStatus(WindowStatus.IDLE, "无");
        }

        appendLog("[系统] 叫号服务中心启动，窗口开始自动叫号");
        LogUtil.info("系统前端界面点击启动，全局线程池开始运行");
        lblLedDisplay.setText("系统已正常激活运行。自动生成客户、窗口开始叫号办理业务。");

        // 重置叫号机状态
        queueMachine.startGenerate();

        // 启动全局所有线程（客户生成线程 + 6窗口业务线程）
        ThreadStarter.startAllThread();
    }

    /**
     * 停止系统：关闭全局线程池，切换为手动叫号模式
     */
    private void stopSystemEngine() {
        isRunning = false;
        isAutoCalling = false;

        // 系统按钮恢复为启动状态
        btnToggleSystem.setText("启动系统");
        btnToggleSystem.setBackground(new Color(130, 224, 170));

        // 自动叫号按钮恢复为初始禁用状态
        btnToggleAuto.setText("启动自动叫号");
        btnToggleAuto.setBackground(new Color(130, 224, 170));
        btnToggleAuto.setEnabled(false);

        lblEngineStatus.setText("已停止");
        lblEngineStatus.setForeground(new Color(192, 57, 43));

        // 禁用手动叫号按钮
        for (JButton btn : btnManualCall) {
            btn.setEnabled(false);
        }

        // 停止叫号机生成（非阻塞）
        queueMachine.stopGenerate();

        // 停止窗口循环（非阻塞，只设置标志位）
        ThreadStarter.stopWindowTasks();

        // 所有窗口暂停
        for (WindowCard card : windowCards) {
            card.setStatus(WindowStatus.PAUSED, "无");
        }

        // 清空队列模型
        modelNormal.clear();
        modelSpecial.clear();
        modelVip.clear();

        refreshStatistics();
        appendLog("[系统] 叫号系统已停止");
        LogUtil.info("前端界面停止按钮触发，全部线程池关闭");
        lblLedDisplay.setText("叫号机系统已关闭 (SYSTEM OFF)。");

        // 防止重启竞态：禁用启动按钮，等后台shutdown完成后再恢复
        isShuttingDown = true;
        btnToggleSystem.setEnabled(false);

        new Thread(() -> {
            try {
                ThreadStarter.shutdownPools();
            } finally {
                SwingUtilities.invokeLater(() -> {
                    isShuttingDown = false;
                    btnToggleSystem.setEnabled(true);
                });
            }
        }, "pool-shutdown-thread").start();
    }

    /**
     * 停止自动叫号：仅停止窗口自动服务，客户继续生成排队
     * 手动叫号按钮变为可用
     */
    private void stopAutoCallingEngine() {
        isAutoCalling = false;

        btnToggleAuto.setText("启动自动叫号");
        btnToggleAuto.setBackground(new Color(130, 224, 170));
        lblEngineStatus.setText("运行中 (手动)");
        lblEngineStatus.setForeground(new Color(243, 156, 18)); // 橙色提示

        // 启用手动叫号按钮
        for (JButton btn : btnManualCall) {
            btn.setEnabled(true);
        }

        // 仅停止窗口自动服务，客户生成继续
        ThreadStarter.stopAutoCalling();

        // 窗口切换为暂停状态
        for (WindowCard card : windowCards) {
            card.setStatus(WindowStatus.PAUSED, "无");
        }

        appendLog("[系统] 自动叫号已停止，切换为手动叫号模式");
        LogUtil.info("自动叫号停止，手动叫号按钮已启用");
        lblLedDisplay.setText("自动叫号已关闭。客户仍在排队，请使用手动叫号按钮为窗口分配客户。");
    }

    /**
     * 恢复自动叫号：重新启动窗口自动服务（客户生成从未停止）
     */
    private void startAutoCallingEngine() {
        isAutoCalling = true;

        btnToggleAuto.setText("停止自动叫号");
        btnToggleAuto.setBackground(new Color(245, 160, 150));
        lblEngineStatus.setText("运行中 (自动)");
        lblEngineStatus.setForeground(new Color(39, 174, 96));

        // 禁用手动叫号按钮
        for (JButton btn : btnManualCall) {
            btn.setEnabled(false);
        }

        // 恢复窗口自动叫号线程（客户生成始终在运行）
        ThreadStarter.startAutoCalling();

        // 窗口设为空闲
        for (WindowCard card : windowCards) {
            card.setStatus(WindowStatus.IDLE, "无");
        }

        appendLog("[系统] 自动叫号已恢复");
        LogUtil.info("自动叫号恢复运行");
        lblLedDisplay.setText("自动叫号已恢复。窗口自动叫号办理业务。");
    }

    /**
     * 启动UI刷新定时器：每秒从后端读取队列数据渲染界面
     */
    private void startUiRefreshTimer() {
        uiRefreshTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshQueueList();
                refreshStatistics();
            }
        });
        uiRefreshTimer.start();
    }

    private void refreshQueueList() {
        modelNormal.clear();
        modelSpecial.clear();
        modelVip.clear();

        LinkedBlockingQueue<Customer> normalQueue = queueMachine.getQueueByType(BusinessTypeEnum.NORMAL);
        LinkedBlockingQueue<Customer> specialQueue = queueMachine.getQueueByType(BusinessTypeEnum.SPECIAL);
        LinkedBlockingQueue<Customer> vipQueue = queueMachine.getQueueByType(BusinessTypeEnum.VIP);

        for (Customer c : normalQueue) {
            modelNormal.addElement(c.getShowNo());
        }
        for (Customer c : specialQueue) {
            modelSpecial.addElement(c.getShowNo());
        }
        for (Customer c : vipQueue) {
            modelVip.addElement(c.getShowNo());
        }

        refreshWindowCards();
    }

    private void refreshWindowCards() {
        if (!isRunning) {
            // 系统已停止，不覆盖窗口状态（保持当前显示）
            return;
        }

        java.util.Map<Integer, service.QueueMachineService.WindowStatusInfo> statusMap = queueMachine.getAllWindowStatus();
        for (WindowCard card : windowCards) {
            service.QueueMachineService.WindowStatusInfo status = statusMap.get(card.getWindowId());
            if (status != null) {
                if (status.isBusy()) {
                    card.setStatus(WindowStatus.BUSY, status.getCurrentCustomer());
                } else {
                    card.setStatus(WindowStatus.IDLE, status.getCurrentCustomer());
                }
            }
        }
    }

    /**
     * 刷新统计面板数据
     */
    private void refreshStatistics() {
        // 从已服务计数器读取（非阻塞，即时获取）
        QueueMachineService.ServedCounts counts = queueMachine.getServedCounts();

        // 排队等待中的人数
        LinkedBlockingQueue<Customer> normalQueue = queueMachine.getQueueByType(BusinessTypeEnum.NORMAL);
        LinkedBlockingQueue<Customer> specialQueue = queueMachine.getQueueByType(BusinessTypeEnum.SPECIAL);
        LinkedBlockingQueue<Customer> vipQueue = queueMachine.getQueueByType(BusinessTypeEnum.VIP);

        int normalWait = normalQueue.size();
        int specialWait = specialQueue.size();
        int vipWait = vipQueue.size();

        // 显示格式：已服务X人 (等待Y人)
        lblNormalCountVal.setText("已服务" + counts.getNormal() + "人 " + (normalWait > 0 ? "(等待" + normalWait + "人)" : ""));
        lblSpecialCountVal.setText("已服务" + counts.getSpecial() + "人 " + (specialWait > 0 ? "(等待" + specialWait + "人)" : ""));
        lblVipCountVal.setText("已服务" + counts.getVip() + "人 " + (vipWait > 0 ? "(等待" + vipWait + "人)" : ""));
        lblTotalCountVal.setText(counts.getTotal() + " 人");
    }

    /**
     * 系统日志追加输出
     */
    private void appendLog(String log) {
        String time = DateUtil.formatDateTime(new Date());
        txtLog.append("[" + time + "] " + log + "\n");
        txtLog.setCaretPosition(txtLog.getDocument().getLength());
    }

    /**
     * 刷新右上角系统时间
     */
    private void startTimeCounter() {
        timeTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                lblSystemTime.setText("系统时间: " + DateUtil.formatDateTime(new Date()));
            }
        });
        timeTimer.start();
    }

    /**
     * 窗口关闭时清理资源：停止定时器、线程、COM组件
     */
    private void cleanupAndExit() {
        // 停止UI刷新定时器
        if (uiRefreshTimer != null) uiRefreshTimer.stop();
        if (timeTimer != null) timeTimer.stop();

        // 停止系统引擎（非阻塞部分）
        if (isRunning) {
            isRunning = false;
            queueMachine.stopGenerate();
            ThreadStarter.stopWindowTasks();
        }

        // 关闭线程池和语音服务
        ThreadStarter.shutdownPools();
        VoiceUtil.shutdown();

        System.exit(0);
    }

    /**
     * 手动叫号：从排队队列拉取一个客户到指定窗口，并语音播报
     */
    private void manualCallNumber(int windowId) {
        // 检查窗口是否正在服务中
        WindowCard card = windowCards[windowId - 1];
        if (card.getStatus() == WindowStatus.BUSY) {
            appendLog("[手动] 窗口" + windowId + " 正忙，叫号取消: " + card.getCurrentCustomer());
            JOptionPane.showMessageDialog(this,
                    "窗口" + windowId + " 当前正在服务中（" + card.getCurrentCustomer() + "），请等待服务完成后再叫号！",
                    "窗口忙碌",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 从队列拉取客户（callNumber 内部已包含语音播报）
        Customer customer = queueMachine.callNumber(windowId);

        if (customer != null) {
            // 更新窗口卡片为服务中状态
            card.setStatus(WindowStatus.BUSY, customer.getShowNo());
            queueMachine.updateWindowStatus(windowId, customer.getShowNo(), true);

            appendLog("[手动] 窗口" + windowId + " 叫号: " + customer.getShowNo());
            refreshStatistics();
            refreshQueueList();

            // 3秒后自动完成服务并恢复窗口空闲
            Timer resetTimer = new Timer(3000, evt -> {
                if (!isRunning && !isAutoCalling) {
                    // 系统已停止，跳过归档避免数据错乱
                    card.setStatus(WindowStatus.IDLE, "无");
                    return;
                }
                queueMachine.finishService(windowId, customer, 3);
                queueMachine.updateWindowStatus(windowId, "无", false);
                card.setStatus(WindowStatus.IDLE, "无");
                refreshStatistics();
                appendLog("[手动] 窗口" + windowId + " 服务完成: " + customer.getShowNo());
            });
            resetTimer.setRepeats(false);
            resetTimer.start();
        } else {
            appendLog("[手动] 窗口" + windowId + " 叫号失败: 队列为空");
            JOptionPane.showMessageDialog(this,
                    "当前所有队列均无等待客户！",
                    "手动叫号提示",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * 切换静音状态（关闭/开启音量）
     */
    private void toggleMute() {
        isMuted = !isMuted;
        if (isMuted) {
            btnToggleMute.setText("开启音量");
            btnToggleMute.setBackground(new Color(245, 160, 150));
            VoiceUtil.setVolume(0);
            appendLog("[系统] 音量已关闭");
        } else {
            btnToggleMute.setText("关闭音量");
            btnToggleMute.setBackground(new Color(185, 190, 195));
            VoiceUtil.setVolume(100);
            appendLog("[系统] 音量已开启");
        }
    }

    /**
     * 切换日志面板的显示/隐藏
     */
    private void toggleLogVisibility() {
        isLogVisible = !isLogVisible;
        logScroll.setVisible(isLogVisible);
        if (isLogVisible) {
            btnToggleLog.setText("隐藏日志");
        } else {
            btnToggleLog.setText("显示日志");
        }
        // 刷新布局
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    // --- Window 状态枚举定义 ---
    private enum WindowStatus {
        IDLE,    // 空闲
        BUSY,    // 正在服务
        PAUSED   // 暂停服务
    }

    /**
     * 自定义业务窗口卡片组件
     */
    private static class WindowCard extends JPanel {
        private final int windowId;
        private final String typeName;

        private final JLabel lblName;
        private final JLabel lblStatus;
        private final JLabel lblCustomer;

        private WindowStatus currentStatus;
        private String currentCustomerStr = "无";

        public WindowCard(int windowId, String typeName) {
            this.windowId = windowId;
            this.typeName = typeName;
            this.currentStatus = WindowStatus.PAUSED;

            setLayout(new GridLayout(3, 1, 3, 3));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(220, 224, 230), 1),
                    BorderFactory.createEmptyBorder(10, 10, 10, 10)
            ));

            // 1. 窗口号及属性
            lblName = new JLabel(windowId + " 号 " + typeName, JLabel.CENTER);
            lblName.setFont(new Font("微软雅黑", Font.BOLD, 13));
            lblName.setForeground(new Color(52, 73, 94));

            // 2. 状态警示条
            lblStatus = new JLabel("暂停服务", JLabel.CENTER);
            lblStatus.setFont(new Font("微软雅黑", Font.BOLD, 12));
            lblStatus.setOpaque(true);
            lblStatus.setBackground(new Color(189, 195, 199)); // 初始灰色
            lblStatus.setForeground(Color.WHITE);

            // 3. 服务客户号
            lblCustomer = new JLabel("当前服务: " + currentCustomerStr, JLabel.CENTER);
            lblCustomer.setFont(new Font("微软雅黑", Font.PLAIN, 12));
            lblCustomer.setForeground(Color.GRAY);

            add(lblName);
            add(lblStatus);
            add(lblCustomer);
        }

        /**
         * 窗口状态机流转控制
         */
        public void setStatus(WindowStatus status, String customer) {
            this.currentStatus = status;
            this.currentCustomerStr = customer;
            this.lblCustomer.setText("当前服务: " + customer);

            switch (status) {
                case IDLE:
                    lblStatus.setText("空闲中 (欢迎光临)");
                    lblStatus.setBackground(new Color(46, 204, 113)); // 健康纯绿
                    lblCustomer.setForeground(Color.GRAY);
                    break;
                case BUSY:
                    lblStatus.setText("业务处理中...");
                    lblStatus.setBackground(new Color(231, 76, 60)); // 繁忙深红
                    lblCustomer.setForeground(new Color(44, 62, 80));
                    break;
                case PAUSED:
                    lblStatus.setText("暂停服务 (CLOSED)");
                    lblStatus.setBackground(new Color(149, 165, 166)); // 停滞灰
                    lblCustomer.setForeground(Color.LIGHT_GRAY);
                    break;
            }
        }

        public WindowStatus getStatus() {
            return currentStatus;
        }

        public int getWindowId() {
            return windowId;
        }

        public String getCurrentCustomer() {
            return currentCustomerStr;
        }
    }
}